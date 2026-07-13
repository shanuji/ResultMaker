package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ResultViewModel
import com.example.ui.components.ExcelBorderColor
import com.example.ui.components.ExcelGreen

private data class SubjectStats(
    val subjectName: String,
    val appeared: Int,
    val passed: Int,
    val passPct: Double,
    val distt: Int,
    val qi: Int,
    val rangeCounts: IntArray
)

@Composable
fun SummarySheetScreen(
    viewModel: ResultViewModel,
    modifier: Modifier = Modifier
) {
    val subjects by viewModel.subjectsFlow.collectAsState(initial = emptyList())
    val evaluations by viewModel.evaluationsState.collectAsState()

    val horizontalScrollState = rememberScrollState()
    val verticalScrollState = rememberScrollState()

    // 13 score ranges matching columns G to S
    val scoreRanges = listOf(
        "0-20", "21-32.9", "33-40", "41-50", "51-59.9", "60",
        "61-70", "71-74.9", "75-80", "81-90", "90", "91-94.9", "95-100"
    )

    // Compute stats for all subjects reactively
    val subjectStatsList = remember(subjects, evaluations) {
        subjects.map { subject ->
            var appeared = 0
            var passed = 0
            var distt = 0
            var qi = 0
            val rangeCounts = IntArray(scoreRanges.size)

            evaluations.forEach { eval ->
                val total = eval.subjectTotals[subject.id] ?: 0.0
                val isAb = eval.subjectAbsent[subject.id] ?: false
                val status = eval.subjectStatuses[subject.id] ?: ""

                if (!isAb) {
                    appeared++
                    if (status != "FAIL") passed++
                    if (status == "DISTT") distt++
                    if (status == "QI") qi++

                    val pct = if (subject.maxMarks > 0) (total / subject.maxMarks) * 100.0 else 0.0
                    val rIdx = when {
                        pct <= 20.0 -> 0
                        pct <= 32.9 -> 1
                        pct <= 40.0 -> 2
                        pct <= 50.0 -> 3
                        pct <= 59.99 -> 4
                        pct <= 60.01 -> 5  // covers exactly 60
                        pct <= 70.0 -> 6
                        pct <= 74.9 -> 7
                        pct <= 80.0 -> 8
                        pct < 90.0 -> 9   // up to 89.99
                        pct <= 90.01 -> 10 // exactly 90
                        pct <= 94.9 -> 11
                        else -> 12
                    }
                    if (rIdx in rangeCounts.indices) {
                        rangeCounts[rIdx]++
                    }
                }
            }

            val passPctVal = if (appeared > 0) (passed.toDouble() / appeared) * 100.0 else 0.0

            SubjectStats(
                subjectName = subject.name,
                appeared = appeared,
                passed = passed,
                passPct = passPctVal,
                distt = distt,
                qi = qi,
                rangeCounts = rangeCounts
            )
        }
    }

    // Class aggregate calculations
    val totalStudents = evaluations.size
    val passCount = evaluations.count { it.passFail == "PASS" }
    val failCount = evaluations.count { it.passFail == "FAIL" }
    val classPassPct = if (totalStudents > 0) (passCount.toDouble() / totalStudents) * 100.0 else 0.0
    val classFailPct = if (totalStudents > 0) (failCount.toDouble() / totalStudents) * 100.0 else 0.0

    // Sum row aggregates
    val sumAppeared = subjectStatsList.sumOf { it.appeared }
    val sumPassed = subjectStatsList.sumOf { it.passed }
    val sumDistt = subjectStatsList.sumOf { it.distt }
    val sumQi = subjectStatsList.sumOf { it.qi }
    val sumRangeCounts = IntArray(scoreRanges.size) { rIdx ->
        subjectStatsList.sumOf { it.rangeCounts[rIdx] }
    }

    // Grid Dimensions
    val rowNoWidth = 24.dp
    val colAWidth = 90.dp
    val colBWidth = 70.dp
    val colCWidth = 60.dp
    val colDWidth = 65.dp
    val colEWidth = 60.dp
    val colFWidth = 50.dp
    val colGToSWidth = 58.dp
    val rowHeight = 28.dp

    // Color Palette
    val excelGrayHeader = Color(0xFFECEFF1)
    val excelGrayBorder = ExcelBorderColor
    val excelYellowHeader = Color(0xFFFFF59D) // Light yellow headers
    val excelPassGreenBg = Color(0xFFC8E6C9)
    val excelFailRedBg = Color(0xFFFFCCBC)

    @Composable
    fun ExcelCell(
        text: String,
        width: Dp,
        backgroundColor: Color = Color.White,
        textColor: Color = Color.Black,
        fontWeight: FontWeight? = null,
        textAlign: TextAlign = TextAlign.Start,
        fontSize: androidx.compose.ui.unit.TextUnit = 10.sp,
        height: Dp = rowHeight
    ) {
        Box(
            modifier = Modifier
                .width(width)
                .height(height)
                .background(backgroundColor)
                .border(0.5.dp, excelGrayBorder)
                .padding(horizontal = 4.dp),
            contentAlignment = when (textAlign) {
                TextAlign.Center -> Alignment.Center
                TextAlign.End -> Alignment.CenterEnd
                else -> Alignment.CenterStart
            }
        ) {
            Text(
                text = text,
                color = textColor,
                fontWeight = fontWeight,
                fontSize = fontSize,
                textAlign = textAlign,
                maxLines = 1
            )
        }
    }

    @Composable
    fun ExcelRowHeader(text: String) {
        ExcelCell(
            text = text,
            width = rowNoWidth,
            backgroundColor = excelGrayHeader,
            textColor = Color.DarkGray,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            fontSize = 9.sp
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(8.dp)
    ) {
        Text(
            text = "SUBJECT SCORE DISTRIBUTION SUMMARY",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = ExcelGreen,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Main Spreadsheet scrollable container
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(0.5.dp, excelGrayBorder)
                .verticalScroll(verticalScrollState)
        ) {
            // ================== COLUMN LETTERS ROW (A to S) ==================
            Row(modifier = Modifier.fillMaxWidth()) {
                // S.No/Row corner header
                ExcelRowHeader("")
                
                // Frozen Column Letters A-F
                Row {
                    val letters = listOf("A", "B", "C", "D", "E", "F")
                    val widths = listOf(colAWidth, colBWidth, colCWidth, colDWidth, colEWidth, colFWidth)
                    letters.forEachIndexed { i, letter ->
                        ExcelCell(
                            text = letter,
                            width = widths[i],
                            backgroundColor = excelGrayHeader,
                            textColor = Color.Gray,
                            textAlign = TextAlign.Center,
                            fontSize = 9.sp
                        )
                    }
                }

                // Scrollable Column Letters G-S
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScrollState)
                ) {
                    val lettersGToS = listOf("G", "H", "I", "J", "K", "L", "M", "N", "O", "P", "Q", "R", "S")
                    lettersGToS.forEach { letter ->
                        ExcelCell(
                            text = letter,
                            width = colGToSWidth,
                            backgroundColor = excelGrayHeader,
                            textColor = Color.Gray,
                            textAlign = TextAlign.Center,
                            fontSize = 9.sp
                        )
                    }
                }
            }

            // ================== ROW 1: HEADERS ROW ==================
            Row(modifier = Modifier.fillMaxWidth()) {
                ExcelRowHeader("1")

                // Frozen Headers A-F
                Row {
                    ExcelCell("SUBJECT", colAWidth, backgroundColor = excelYellowHeader, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    ExcelCell("APPEARED", colBWidth, backgroundColor = excelYellowHeader, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    ExcelCell("PASS", colCWidth, backgroundColor = excelYellowHeader, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    ExcelCell("PASS %", colDWidth, backgroundColor = excelYellowHeader, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    ExcelCell("DISTT", colEWidth, backgroundColor = excelYellowHeader, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    ExcelCell("QI", colFWidth, backgroundColor = excelYellowHeader, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }

                // Scrollable Headers G-S
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScrollState)
                ) {
                    scoreRanges.forEach { range ->
                        ExcelCell(range, colGToSWidth, backgroundColor = excelYellowHeader, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
            }

            // ================== ROWS 2 to 8: SUBJECT DATA ROWS ==================
            // Standard Excel sheet has subjects list
            subjectStatsList.forEachIndexed { sIdx, stats ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    ExcelRowHeader((sIdx + 2).toString())

                    // Frozen Subject Portion
                    Row {
                        ExcelCell(stats.subjectName, colAWidth, fontWeight = FontWeight.Bold)
                        ExcelCell(stats.appeared.toString(), colBWidth, textAlign = TextAlign.Center)
                        ExcelCell(stats.passed.toString(), colCWidth, textAlign = TextAlign.Center)
                        ExcelCell(String.format("%.1f%%", stats.passPct), colDWidth, textAlign = TextAlign.Center)
                        ExcelCell(stats.distt.toString(), colEWidth, textAlign = TextAlign.Center)
                        ExcelCell(stats.qi.toString(), colFWidth, textAlign = TextAlign.Center)
                    }

                    // Scrollable Distribution Counts
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(horizontalScrollState)
                    ) {
                        stats.rangeCounts.forEach { count ->
                            ExcelCell(count.toString(), colGToSWidth, textAlign = TextAlign.Center)
                        }
                    }
                }
            }

            // If there are fewer than 7 subjects, fill up to Row 8 so SUM is exactly at Row 10
            val remainingSubjectPadding = 7 - subjectStatsList.size
            if (remainingSubjectPadding > 0) {
                for (i in 0 until remainingSubjectPadding) {
                    val sIdx = subjectStatsList.size + i
                    Row(modifier = Modifier.fillMaxWidth()) {
                        ExcelRowHeader((sIdx + 2).toString())

                        // Frozen
                        Row {
                            ExcelCell("", colAWidth)
                            ExcelCell("", colBWidth)
                            ExcelCell("", colCWidth)
                            ExcelCell("", colDWidth)
                            ExcelCell("", colEWidth)
                            ExcelCell("", colFWidth)
                        }

                        // Scrollable
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(horizontalScrollState)
                        ) {
                            scoreRanges.forEach { _ ->
                                ExcelCell("", colGToSWidth)
                            }
                        }
                    }
                }
            }

            // ================== ROW 9: BLANK SEPARATOR ROW ==================
            Row(modifier = Modifier.fillMaxWidth()) {
                ExcelRowHeader("9")

                Row {
                    ExcelCell("", colAWidth)
                    ExcelCell("", colBWidth)
                    ExcelCell("", colCWidth)
                    ExcelCell("", colDWidth)
                    ExcelCell("", colEWidth)
                    ExcelCell("", colFWidth)
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScrollState)
                ) {
                    scoreRanges.forEach { _ ->
                        ExcelCell("", colGToSWidth)
                    }
                }
            }

            // ================== ROW 10: SUM ROW ==================
            Row(modifier = Modifier.fillMaxWidth()) {
                ExcelRowHeader("10")

                // Frozen Sum columns
                Row {
                    ExcelCell("SUM", colAWidth, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    ExcelCell(sumAppeared.toString(), colBWidth, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    ExcelCell(sumPassed.toString(), colCWidth, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    ExcelCell("", colDWidth) // Pass % sum is empty
                    ExcelCell(sumDistt.toString(), colEWidth, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    ExcelCell("", colFWidth) // QI sum is empty
                }

                // Scrollable Sum columns
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScrollState)
                ) {
                    sumRangeCounts.forEach { sumCount ->
                        ExcelCell(sumCount.toString(), colGToSWidth, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
            }

            // ================== ROWS 11 to 13: BLANK ROWS ==================
            for (r in 11..13) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    ExcelRowHeader(r.toString())

                    Row {
                        ExcelCell("", colAWidth)
                        ExcelCell("", colBWidth)
                        ExcelCell("", colCWidth)
                        ExcelCell("", colDWidth)
                        ExcelCell("", colEWidth)
                        ExcelCell("", colFWidth)
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(horizontalScrollState)
                    ) {
                        scoreRanges.forEach { _ ->
                            ExcelCell("", colGToSWidth)
                        }
                    }
                }
            }

            // ================== ROW 14: PASS PERCENTAGE ROW ==================
            Row(modifier = Modifier.fillMaxWidth()) {
                ExcelRowHeader("14")

                // Frozen columns (blank)
                Row {
                    ExcelCell("", colAWidth)
                    ExcelCell("", colBWidth)
                    ExcelCell("", colCWidth)
                    ExcelCell("", colDWidth)
                    ExcelCell("", colEWidth)
                    ExcelCell("", colFWidth)
                }

                // Scrollable columns with centered PASS indicator at column I and value at column J
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScrollState)
                ) {
                    scoreRanges.forEachIndexed { rIdx, _ ->
                        when (rIdx) {
                            2 -> ExcelCell("PASS", colGToSWidth, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            3 -> ExcelCell(String.format("%.1f%%", classPassPct), colGToSWidth, backgroundColor = excelPassGreenBg, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            else -> ExcelCell("", colGToSWidth)
                        }
                    }
                }
            }

            // ================== ROW 15: FAIL PERCENTAGE ROW ==================
            Row(modifier = Modifier.fillMaxWidth()) {
                ExcelRowHeader("15")

                // Frozen columns (blank)
                Row {
                    ExcelCell("", colAWidth)
                    ExcelCell("", colBWidth)
                    ExcelCell("", colCWidth)
                    ExcelCell("", colDWidth)
                    ExcelCell("", colEWidth)
                    ExcelCell("", colFWidth)
                }

                // Scrollable columns with centered FAIL indicator at column I and value at column J
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScrollState)
                ) {
                    scoreRanges.forEachIndexed { rIdx, _ ->
                        when (rIdx) {
                            2 -> ExcelCell("FAIL", colGToSWidth, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            3 -> ExcelCell(String.format("%.1f%%", classFailPct), colGToSWidth, backgroundColor = excelFailRedBg, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            else -> ExcelCell("", colGToSWidth)
                        }
                    }
                }
            }

            // Add extra blank rows to let it look like a fully scrollable large Excel grid
            for (r in 16..25) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    ExcelRowHeader(r.toString())

                    Row {
                        ExcelCell("", colAWidth)
                        ExcelCell("", colBWidth)
                        ExcelCell("", colCWidth)
                        ExcelCell("", colDWidth)
                        ExcelCell("", colEWidth)
                        ExcelCell("", colFWidth)
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(horizontalScrollState)
                    ) {
                        scoreRanges.forEach { _ ->
                            ExcelCell("", colGToSWidth)
                        }
                    }
                }
            }
        }
    }
}
