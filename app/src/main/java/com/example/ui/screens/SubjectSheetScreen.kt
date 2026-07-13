package com.example.ui.screens

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AssessmentComponent
import com.example.data.Subject
import com.example.ui.ResultViewModel
import com.example.ui.components.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectSheetScreen(
    subject: Subject,
    viewModel: ResultViewModel,
    modifier: Modifier = Modifier
) {
    val students by viewModel.studentsFlow.collectAsState(initial = emptyList())
    val components by viewModel.componentsFlow.collectAsState(initial = emptyList())
    val marks by viewModel.marksFlow.collectAsState(initial = emptyList())
    val evaluations by viewModel.evaluationsState.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    val horizontalScrollState = rememberScrollState()

    val subComponents = remember(components, subject.id) {
        components.filter { it.subjectId == subject.id }
    }

    val filteredStudents = remember(students, searchQuery) {
        if (searchQuery.isBlank()) {
            students
        } else {
            students.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                        it.rollNo.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    // Calculate subject-specific stats
    val stats = remember(evaluations, subject.id) {
        var appeared = 0
        var passed = 0
        var failed = 0
        var qi = 0
        var distt = 0

        evaluations.forEach { eval ->
            val isAb = eval.subjectAbsent[subject.id] ?: false
            val status = eval.subjectStatuses[subject.id] ?: ""

            if (!isAb) {
                appeared++
                when (status) {
                    "FAIL" -> failed++
                    "PASS" -> passed++
                    "QI" -> { passed++; qi++ }
                    "DISTT" -> { passed++; distt++ }
                }
            } else {
                // Absent are counted as failed overall, or excluded from appeared
                failed++
            }
        }
        val passPercentage = if (appeared > 0) (passed.toDouble() / appeared) * 100 else 0.0
        
        mapOf(
            "Appeared" to appeared.toDouble(),
            "Passed" to passed.toDouble(),
            "Failed" to failed.toDouble(),
            "QI" to qi.toDouble(),
            "DISTT" to distt.toDouble(),
            "Pass %" to passPercentage
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Sheet Title & Basic Config info
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "${subject.name} Subject Sheet",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = ExcelGreen
                )
                Text(
                    text = "Passing marks: ${subject.passingMarks.toInt()}/${subject.maxMarks.toInt()} | Pass/Fail: ${if (subject.includeInPassFail) "Yes" else "No"} | Pct: ${if (subject.includeInPercentage) "Yes" else "No"}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        }

        // Stats summary card (Appeared, Passed, Failed, Pass %, QI, DISTT)
        Card(
            colors = CardDefaults.cardColors(containerColor = ExcelLightGreen),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("Appeared", "Passed", "Failed", "QI", "DISTT").forEach { label ->
                    val value = stats[label] ?: 0.0
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ExcelGreen)
                        Text(text = value.toInt().toString(), fontSize = 16.sp, fontWeight = FontWeight.Black)
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "Pass %", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ExcelGreen)
                    Text(text = String.format("%.1f%%", stats["Pass %"] ?: 0.0), fontSize = 16.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        // Search Student
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search student in ${subject.name} sheet...", fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ExcelGreen) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ExcelGreen
            )
        )

        // Spreadsheet Table Layout (with Freeze Pane on Left)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(0.5.dp, ExcelBorderColor)
        ) {
            // Header Row
            Row(modifier = Modifier.fillMaxWidth()) {
                // Frozen Column Header
                Row(modifier = Modifier.background(ExcelGreen)) {
                    ExcelHeaderCell("Name", 150.dp)
                }

                // Scrollable Column Headers
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScrollState)
                        .background(ExcelGreen)
                ) {
                    ExcelHeaderCell("S.No.", 50.dp)
                    ExcelHeaderCell("Roll No.", 80.dp)
                    subComponents.forEach { comp ->
                        ExcelHeaderCell("${comp.name}\n(Max ${comp.maxMarks.toInt()})", 90.dp)
                    }
                    ExcelHeaderCell("TOTAL", 95.dp)
                    ExcelHeaderCell("Status", 95.dp)
                }
            }

            // Student Rows
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                itemsIndexed(filteredStudents) { index, student ->
                    val isAlternate = index % 2 != 0
                    val eval = evaluations.find { it.student.id == student.id }
                    
                    val subjectTotal = eval?.subjectTotals?.get(subject.id) ?: 0.0
                    val isAbsent = eval?.subjectAbsent?.get(subject.id) ?: false
                    val status = eval?.subjectStatuses?.get(subject.id) ?: ""

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Frozen Left Portion (Name only)
                        Row {
                            ExcelDataCell(
                                text = student.name,
                                width = 150.dp,
                                isAlternate = isAlternate,
                                alternateColor = ExcelLightBlue
                            )
                        }

                        // Scrollable Right Portion
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(horizontalScrollState)
                        ) {
                            ExcelDataCell(
                                text = (index + 1).toString(),
                                width = 50.dp,
                                isAlternate = isAlternate,
                                alternateColor = ExcelLightBlue,
                                textAlign = TextAlign.Center
                            )
                            ExcelDataCell(
                                text = student.rollNo,
                                width = 80.dp,
                                isAlternate = isAlternate,
                                fontWeight = FontWeight.Medium,
                                alternateColor = ExcelLightBlue,
                                textAlign = TextAlign.Center
                            )
                            subComponents.forEach { comp ->
                                val markKey = "${student.id}_${subject.id}_${comp.id}"
                                val currentMark = marks.find {
                                    it.studentId == student.id &&
                                            it.subjectId == subject.id &&
                                            it.componentId == comp.id
                                }?.marks ?: ""

                                ExcelEditableCell(
                                    value = currentMark,
                                    width = 90.dp,
                                    onValueChange = { newValue ->
                                        viewModel.saveMark(student.id, subject.id, comp.id, newValue)
                                    },
                                    maxLimit = comp.maxMarks,
                                    isAlternate = isAlternate,
                                    alternateColor = ExcelLightBlue
                                )
                            }

                            // TOTAL
                            val totalText = if (isAbsent) "AB" else subjectTotal.toString()
                            ExcelDataCell(
                                text = totalText,
                                width = 95.dp,
                                isAlternate = isAlternate,
                                fontWeight = FontWeight.Bold,
                                textColor = if (isAbsent) Color(0xFFD84315) else Color.Black,
                                alternateColor = ExcelLightBlue,
                                textAlign = TextAlign.Center
                            )

                            // Status
                            ExcelDataCell(
                                text = status,
                                width = 95.dp,
                                isAlternate = isAlternate,
                                fontWeight = FontWeight.Bold,
                                textColor = when (status) {
                                    "FAIL" -> Color(0xFFD32F2F)
                                    "PASS" -> Color(0xFF388E3C)
                                    "QI" -> Color(0xFF1976D2)
                                    "DISTT" -> Color(0xFFE65100)
                                    else -> Color.Gray
                                },
                                alternateColor = ExcelLightBlue,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
