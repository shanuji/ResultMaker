package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.repository.ResultRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream

sealed class NavigationTab {
    object MasterList : NavigationTab()
    data class SubjectSheet(val subject: Subject) : NavigationTab()
    object SummarySheet : NavigationTab()
    object FinalSheet : NavigationTab()
    object Configuration : NavigationTab()
}

data class StudentEvaluation(
    val student: Student,
    val subjectTotals: Map<Int, Double>,          // subjectId -> total marks
    val subjectAbsent: Map<Int, Boolean>,          // subjectId -> true if any component is absent
    val subjectStatuses: Map<Int, String>,         // subjectId -> "PASS", "FAIL", "AB", "QI", "DISTT"
    val grandTotal: Double,
    val maxGrandTotal: Double,
    val percentage: Double,
    val passFail: String,                          // "PASS" or "FAIL"
    val remark: String,
    var rank: Int = 0
)

class ResultViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val repository = ResultRepository(db)

    // Raw Data Streams
    val studentsFlow = repository.allStudentsFlow
    val subjectsFlow = repository.allSubjectsFlow
    val componentsFlow = repository.allComponentsFlow
    val marksFlow = repository.allMarksFlow
    val remarkRulesFlow = repository.allRemarkRulesFlow

    // UI Navigation State
    private val _currentTab = MutableStateFlow<NavigationTab>(NavigationTab.MasterList)
    val currentTab: StateFlow<NavigationTab> = _currentTab.asStateFlow()

    // Export & Action feedback states
    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage = _toastMessage.asSharedFlow()

    init {
        viewModelScope.launch {
            // Prepopulate database if empty on start
            repository.prepopulateDefaults()
        }
    }

    fun switchTab(tab: NavigationTab) {
        _currentTab.value = tab
    }

    // UI actions for Students
    fun addStudent(rollNo: String, name: String) {
        viewModelScope.launch {
            try {
                if (rollNo.isBlank() || name.isBlank()) {
                    _toastMessage.emit("Roll No and Name cannot be empty!")
                    return@launch
                }
                repository.insertStudent(Student(rollNo = rollNo, name = name))
                _toastMessage.emit("Student added successfully!")
            } catch (e: Exception) {
                _toastMessage.emit("Error: Roll No must be unique!")
            }
        }
    }

    fun updateStudent(student: Student) {
        viewModelScope.launch {
            repository.updateStudent(student)
        }
    }

    fun deleteStudent(student: Student) {
        viewModelScope.launch {
            repository.deleteStudent(student)
            _toastMessage.emit("Student deleted!")
        }
    }

    // UI actions for Subjects
    fun addSubject(
        name: String,
        maxMarks: Double,
        passingMarks: Double,
        includeInPassFail: Boolean,
        includeInPercentage: Boolean,
        components: List<Pair<String, Double>>
    ) {
        viewModelScope.launch {
            try {
                if (name.isBlank()) {
                    _toastMessage.emit("Subject name cannot be empty!")
                    return@launch
                }
                val subjectId = repository.insertSubject(
                    Subject(
                        name = name,
                        maxMarks = maxMarks,
                        passingMarks = passingMarks,
                        includeInPassFail = includeInPassFail,
                        includeInPercentage = includeInPercentage
                    )
                ).toInt()

                components.forEach { (compName, compMax) ->
                    repository.insertComponent(
                        AssessmentComponent(
                            subjectId = subjectId,
                            name = compName,
                            maxMarks = compMax
                        )
                    )
                }
                _toastMessage.emit("Subject '$name' added successfully!")
            } catch (e: Exception) {
                _toastMessage.emit("Error adding subject: ${e.message}")
            }
        }
    }

    fun updateSubjectSettings(subject: Subject) {
        viewModelScope.launch {
            repository.updateSubject(subject)
            _toastMessage.emit("Subject settings updated!")
        }
    }

    fun deleteSubject(subject: Subject) {
        viewModelScope.launch {
            repository.deleteSubject(subject)
            _toastMessage.emit("Subject deleted!")
            if (_currentTab.value is NavigationTab.SubjectSheet &&
                (_currentTab.value as NavigationTab.SubjectSheet).subject.id == subject.id) {
                _currentTab.value = NavigationTab.MasterList
            }
        }
    }

    // Save dynamic marks
    fun saveMark(studentId: Int, subjectId: Int, componentId: Int, markValue: String) {
        viewModelScope.launch {
            repository.saveMark(
                StudentMark(
                    studentId = studentId,
                    subjectId = subjectId,
                    componentId = componentId,
                    marks = markValue.trim()
                )
            )
        }
    }

    // UI actions for Remark Rules
    fun addRemarkRule(minPercentage: Double, remark: String) {
        viewModelScope.launch {
            if (remark.isBlank()) return@launch
            repository.insertRemarkRule(RemarkRule(minPercentage = minPercentage, remark = remark))
        }
    }

    fun deleteRemarkRule(rule: RemarkRule) {
        viewModelScope.launch {
            repository.deleteRemarkRule(rule)
        }
    }

    // Clean entire database
    fun clearDatabase() {
        viewModelScope.launch {
            repository.clearAllData()
            repository.prepopulateDefaults()
            _currentTab.value = NavigationTab.MasterList
            _toastMessage.emit("Database reset to defaults!")
        }
    }

    // Core evaluation engine! Combines all reactive flows and produces evaluations.
    val evaluationsState: StateFlow<List<StudentEvaluation>> = combine(
        studentsFlow,
        subjectsFlow,
        componentsFlow,
        marksFlow,
        remarkRulesFlow
    ) { students, subjects, components, marks, remarkRules ->
        evaluateAll(students, subjects, components, marks, remarkRules)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private fun evaluateAll(
        students: List<Student>,
        subjects: List<Subject>,
        components: List<AssessmentComponent>,
        marks: List<StudentMark>,
        remarkRules: List<RemarkRule>
    ): List<StudentEvaluation> {
        val componentsBySubject = components.groupBy { it.subjectId }
        val marksMap = marks.associateBy { "${it.studentId}_${it.subjectId}_${it.componentId}" }

        val evaluations = students.map { student ->
            val subjectTotals = mutableMapOf<Int, Double>()
            val subjectAbsent = mutableMapOf<Int, Boolean>()
            val subjectStatuses = mutableMapOf<Int, String>()

            var grandTotal = 0.0
            var maxGrandTotal = 0.0
            var overallPass = true

            subjects.forEach { subject ->
                val subComponents = componentsBySubject[subject.id] ?: emptyList()
                var hasAB = false
                var hasEvaluatedMarks = false
                var totalSubjectMarks = 0.0

                subComponents.forEach { comp ->
                    val markEntry = marksMap["${student.id}_${subject.id}_${comp.id}"]
                    val markStr = markEntry?.marks ?: ""
                    if (markStr.equals("AB", ignoreCase = true)) {
                        hasAB = true
                    } else if (markStr.isNotBlank()) {
                        val numeric = markStr.toDoubleOrNull() ?: 0.0
                        totalSubjectMarks += numeric
                        hasEvaluatedMarks = true
                    }
                }

                subjectTotals[subject.id] = totalSubjectMarks
                subjectAbsent[subject.id] = hasAB

                // Subject passing status
                val isPassSubject = totalSubjectMarks >= subject.passingMarks && !hasAB
                
                // Score percent for DISTT and QI range checks
                val pct = if (subject.maxMarks > 0) (totalSubjectMarks / subject.maxMarks) * 100.0 else 0.0
                
                val status = when {
                    hasAB -> "AB"
                    !isPassSubject -> "FAIL"
                    pct >= 75.0 -> "DISTT"
                    pct >= 33.0 -> "QI"
                    else -> "PASS"
                }
                subjectStatuses[subject.id] = status

                // Evaluate overall pass/fail based ONLY on Include in Pass/Fail subjects
                if (subject.includeInPassFail) {
                    if (hasAB || totalSubjectMarks < subject.passingMarks) {
                        overallPass = false
                    }
                }

                // Sum grand totals for subjects included in percentage calculations
                if (subject.includeInPercentage) {
                    grandTotal += totalSubjectMarks
                    maxGrandTotal += subject.maxMarks
                }
            }

            val percentage = if (maxGrandTotal > 0) (grandTotal / maxGrandTotal) * 100 else 0.0

            // Overall Pass / Fail text
            val passFailStr = if (overallPass) "PASS" else "FAIL"

            // Compute Remark from thresholds
            val remark = remarkRules
                .filter { percentage >= it.minPercentage }
                .maxByOrNull { it.minPercentage }
                ?.remark ?: "No Remarks"

            StudentEvaluation(
                student = student,
                subjectTotals = subjectTotals,
                subjectAbsent = subjectAbsent,
                subjectStatuses = subjectStatuses,
                grandTotal = grandTotal,
                maxGrandTotal = maxGrandTotal,
                percentage = percentage,
                passFail = passFailStr,
                remark = remark
            )
        }

        // Apply Dense Competition Ranking: 1, 2, 2, 4
        val sortedByPct = evaluations.sortedByDescending { it.percentage }
        var currentRank = 1
        var previousPct = -1.0
        var tieCount = 0

        sortedByPct.forEachIndexed { index, evaluation ->
            if (evaluation.percentage == previousPct) {
                evaluation.rank = currentRank
                tieCount++
            } else {
                currentRank = index + 1
                evaluation.rank = currentRank
                previousPct = evaluation.percentage
                tieCount = 0
            }
        }

        // Return sorted by roll number to maintain default sheet order
        return evaluations.sortedBy { it.student.rollNo }
    }

    // Excel Exporter implementation using Apache POI
    fun exportToExcel(context: Context) {
        viewModelScope.launch {
            try {
                val evaluations = evaluationsState.value
                val students = studentsFlow.first()
                val subjects = subjectsFlow.first()
                val components = componentsFlow.first()
                val marks = marksFlow.first()

                val file = withContext(Dispatchers.IO) {
                    val workbook = XSSFWorkbook()

                    // Excel formatting styles
                    val headerFont = workbook.createFont().apply {
                        bold = true
                        color = org.apache.poi.ss.usermodel.IndexedColors.WHITE.index
                    }
                    val headerStyle = workbook.createCellStyle().apply {
                        fillForegroundColor = org.apache.poi.ss.usermodel.IndexedColors.GREEN.index
                        fillPattern = org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND
                        setFont(headerFont)
                        alignment = org.apache.poi.ss.usermodel.HorizontalAlignment.CENTER
                        setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN)
                        setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN)
                        setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN)
                        setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN)
                    }

                    val boldStyle = workbook.createCellStyle().apply {
                        setFont(workbook.createFont().apply { bold = true })
                    }

                    val cellStyleEven = workbook.createCellStyle().apply {
                        setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN)
                        setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN)
                        setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN)
                        setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN)
                    }

                    val cellStyleOdd = workbook.createCellStyle().apply {
                        fillForegroundColor = org.apache.poi.ss.usermodel.IndexedColors.GREY_25_PERCENT.index
                        fillPattern = org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND
                        setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN)
                        setBorderTop(org.apache.poi.ss.usermodel.BorderStyle.THIN)
                        setBorderLeft(org.apache.poi.ss.usermodel.BorderStyle.THIN)
                        setBorderRight(org.apache.poi.ss.usermodel.BorderStyle.THIN)
                    }

                    // 1. Master List Sheet
                    val masterSheet = workbook.createSheet("Master_List")
                    masterSheet.createFreezePane(3, 1)
                    val masterHeader = masterSheet.createRow(0)
                    masterHeader.createCell(0).apply { setCellValue("S.No."); setCellStyle(headerStyle) }
                    masterHeader.createCell(1).apply { setCellValue("Roll No"); setCellStyle(headerStyle) }
                    masterHeader.createCell(2).apply { setCellValue("Name"); setCellStyle(headerStyle) }

                    students.forEachIndexed { idx, student ->
                        val row = masterSheet.createRow(idx + 1)
                        val style = if (idx % 2 == 0) cellStyleEven else cellStyleOdd
                        row.createCell(0).apply { setCellValue((idx + 1).toDouble()); setCellStyle(style) }
                        row.createCell(1).apply { setCellValue(student.rollNo); setCellStyle(style) }
                        row.createCell(2).apply { setCellValue(student.name); setCellStyle(style) }
                    }

                    // 2. Individual Subject Sheets
                    val componentsBySub = components.groupBy { it.subjectId }
                    val marksMap = marks.associateBy { "${it.studentId}_${it.subjectId}_${it.componentId}" }

                    subjects.forEach { subject ->
                        val sheet = workbook.createSheet(subject.name)
                        sheet.createFreezePane(3, 1)
                        val subHeader = sheet.createRow(0)
                        subHeader.createCell(0).apply { setCellValue("S.No."); setCellStyle(headerStyle) }
                        subHeader.createCell(1).apply { setCellValue("Roll No."); setCellStyle(headerStyle) }
                        subHeader.createCell(2).apply { setCellValue("Name"); setCellStyle(headerStyle) }

                        val subComponents = componentsBySub[subject.id] ?: emptyList()
                        subComponents.forEachIndexed { cIdx, comp ->
                            subHeader.createCell(3 + cIdx).apply {
                                setCellValue("${comp.name} (${comp.maxMarks.toInt()})")
                                setCellStyle(headerStyle)
                            }
                        }
                        subHeader.createCell(3 + subComponents.size).apply { setCellValue("TOTAL"); setCellStyle(headerStyle) }
                        subHeader.createCell(4 + subComponents.size).apply { setCellValue("Status"); setCellStyle(headerStyle) }

                        students.forEachIndexed { sIdx, student ->
                            val row = sheet.createRow(sIdx + 1)
                            val style = if (sIdx % 2 == 0) cellStyleEven else cellStyleOdd
                            row.createCell(0).apply { setCellValue((sIdx + 1).toDouble()); setCellStyle(style) }
                            row.createCell(1).apply { setCellValue(student.rollNo); setCellStyle(style) }
                            row.createCell(2).apply { setCellValue(student.name); setCellStyle(style) }

                            var subTotal = 0.0
                            var isAbsent = false
                            subComponents.forEachIndexed { cIdx, comp ->
                                val mKey = "${student.id}_${subject.id}_${comp.id}"
                                val markVal = marksMap[mKey]?.marks ?: ""
                                val cell = row.createCell(3 + cIdx).apply { setCellStyle(style) }
                                if (markVal.equals("AB", ignoreCase = true)) {
                                    cell.setCellValue("AB")
                                    isAbsent = true
                                } else if (markVal.isNotBlank()) {
                                    val num = markVal.toDoubleOrNull() ?: 0.0
                                    cell.setCellValue(num)
                                    subTotal += num
                                } else {
                                    cell.setCellValue("")
                                }
                            }

                            // TOTAL
                            row.createCell(3 + subComponents.size).apply {
                                if (isAbsent) setCellValue("AB") else setCellValue(subTotal)
                                setCellStyle(style)
                            }

                            // Status
                            val eval = evaluations.find { it.student.id == student.id }
                            val stat = eval?.subjectStatuses?.get(subject.id) ?: ""
                            row.createCell(4 + subComponents.size).apply {
                                setCellValue(stat)
                                setCellStyle(style)
                            }
                        }
                    }

                    // 3. Summary Sheet
                    val summarySheet = workbook.createSheet("Summary")
                    val sumHeader = summarySheet.createRow(0)
                    sumHeader.createCell(0).apply { setCellValue("SUBJECT"); setCellStyle(headerStyle) }
                    sumHeader.createCell(1).apply { setCellValue("APPEARED"); setCellStyle(headerStyle) }
                    sumHeader.createCell(2).apply { setCellValue("PASS"); setCellStyle(headerStyle) }
                    sumHeader.createCell(3).apply { setCellValue("PASS %"); setCellStyle(headerStyle) }
                    sumHeader.createCell(4).apply { setCellValue("DISTT"); setCellStyle(headerStyle) }
                    sumHeader.createCell(5).apply { setCellValue("QI"); setCellStyle(headerStyle) }

                    // Score ranges headings
                    val ranges = listOf(
                        "0-20", "21-32.9", "33-40", "41-50", "51-59.9", "60",
                        "61-70", "71-74.9", "75-80", "81-90", "91-94.9", "95-100"
                    )
                    ranges.forEachIndexed { rIdx, range ->
                        sumHeader.createCell(6 + rIdx).apply { setCellValue(range); setCellStyle(headerStyle) }
                    }

                    subjects.forEachIndexed { sIdx, subject ->
                        val row = summarySheet.createRow(sIdx + 1)
                        val style = if (sIdx % 2 == 0) cellStyleEven else cellStyleOdd

                        // Calculate aggregates
                        var appeared = 0
                        var passed = 0
                        var distt = 0
                        var qi = 0
                        val rangeCounts = IntArray(ranges.size)

                        evaluations.forEach { eval ->
                            val tot = eval.subjectTotals[subject.id] ?: 0.0
                            val isAb = eval.subjectAbsent[subject.id] ?: false
                            val stat = eval.subjectStatuses[subject.id] ?: ""

                            if (!isAb) {
                                appeared++
                                if (stat != "FAIL") passed++
                                if (stat == "DISTT") distt++
                                if (stat == "QI") qi++

                                val pct = if (subject.maxMarks > 0) (tot / subject.maxMarks) * 100.0 else 0.0
                                val rIdx = when {
                                    pct <= 20.0 -> 0
                                    pct <= 32.9 -> 1
                                    pct <= 40.0 -> 2
                                    pct <= 50.0 -> 3
                                    pct <= 59.9 -> 4
                                    pct == 60.0 -> 5
                                    pct <= 70.0 -> 6
                                    pct <= 74.9 -> 7
                                    pct <= 80.0 -> 8
                                    pct <= 90.0 -> 9
                                    pct <= 94.9 -> 10
                                    else -> 11
                                }
                                rangeCounts[rIdx]++
                            }
                        }

                        val passPct = if (appeared > 0) (passed.toDouble() / appeared) * 100.0 else 0.0

                        row.createCell(0).apply { setCellValue(subject.name); setCellStyle(style) }
                        row.createCell(1).apply { setCellValue(appeared.toDouble()); setCellStyle(style) }
                        row.createCell(2).apply { setCellValue(passed.toDouble()); setCellStyle(style) }
                        row.createCell(3).apply { setCellValue(passPct); setCellStyle(style) }
                        row.createCell(4).apply { setCellValue(distt.toDouble()); setCellStyle(style) }
                        row.createCell(5).apply { setCellValue(qi.toDouble()); setCellStyle(style) }

                        rangeCounts.forEachIndexed { rIdx, count ->
                            row.createCell(6 + rIdx).apply { setCellValue(count.toDouble()); setCellStyle(style) }
                        }
                    }

                    // 4. Final Sheet (The main student summary sheet)
                    val finalSheet = workbook.createSheet("FINAL")
                    finalSheet.createFreezePane(3, 1)
                    val finalHeader = finalSheet.createRow(0)
                    finalHeader.createCell(0).apply { setCellValue("S.No."); setCellStyle(headerStyle) }
                    finalHeader.createCell(1).apply { setCellValue("Roll No."); setCellStyle(headerStyle) }
                    finalHeader.createCell(2).apply { setCellValue("Name"); setCellStyle(headerStyle) }

                    // Dynamic subjects
                    subjects.forEachIndexed { sIdx, subject ->
                        finalHeader.createCell(3 + sIdx).apply { setCellValue(subject.name); setCellStyle(headerStyle) }
                    }

                    val offset = 3 + subjects.size
                    finalHeader.createCell(offset).apply { setCellValue("Grand Total"); setCellStyle(headerStyle) }
                    finalHeader.createCell(offset + 1).apply { setCellValue("Percentage"); setCellStyle(headerStyle) }
                    finalHeader.createCell(offset + 2).apply { setCellValue("Rank"); setCellStyle(headerStyle) }
                    finalHeader.createCell(offset + 3).apply { setCellValue("PASS / FAIL"); setCellStyle(headerStyle) }
                    finalHeader.createCell(offset + 4).apply { setCellValue("Remarks"); setCellStyle(headerStyle) }

                    evaluations.forEachIndexed { idx, eval ->
                        val row = finalSheet.createRow(idx + 1)
                        val style = if (idx % 2 == 0) cellStyleEven else cellStyleOdd

                        row.createCell(0).apply { setCellValue((idx + 1).toDouble()); setCellStyle(style) }
                        row.createCell(1).apply { setCellValue(eval.student.rollNo); setCellStyle(style) }
                        row.createCell(2).apply { setCellValue(eval.student.name); setCellStyle(style) }

                        subjects.forEachIndexed { sIdx, subject ->
                            val tot = eval.subjectTotals[subject.id] ?: 0.0
                            val isAb = eval.subjectAbsent[subject.id] ?: false
                            row.createCell(3 + sIdx).apply {
                                if (isAb) setCellValue("AB") else setCellValue(tot)
                                setCellStyle(style)
                            }
                        }

                        row.createCell(offset).apply { setCellValue(eval.grandTotal); setCellStyle(style) }
                        row.createCell(offset + 1).apply { setCellValue(eval.percentage); setCellStyle(style) }
                        row.createCell(offset + 2).apply { setCellValue(eval.rank.toDouble()); setCellStyle(style) }
                        row.createCell(offset + 3).apply { setCellValue(eval.passFail); setCellStyle(style) }
                        row.createCell(offset + 4).apply { setCellValue(eval.remark); setCellStyle(style) }
                    }

                    // Save to external cache folder
                    val exportDir = File(context.cacheDir, "exports")
                    if (!exportDir.exists()) exportDir.mkdirs()
                    val exportFile = File(exportDir, "ResultMaster_Book.xlsx")

                    val fos = FileOutputStream(exportFile)
                    workbook.write(fos)
                    fos.close()
                    workbook.close()

                    exportFile
                }

                // Share file with other apps
                val fileUri: Uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )

                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                    putExtra(Intent.EXTRA_STREAM, fileUri)
                    putExtra(Intent.EXTRA_SUBJECT, "ResultMaster Exported Workbook")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                val chooser = Intent.createChooser(intent, "Share ResultMaster Excel Workbook")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)

                _toastMessage.emit("Excel file generated and ready for sharing!")
            } catch (e: Exception) {
                _toastMessage.emit("Export failed: ${e.message}")
            }
        }
    }
}
