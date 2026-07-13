package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ResultViewModel
import com.example.ui.components.*

@Composable
fun FinalSheetScreen(
    viewModel: ResultViewModel,
    modifier: Modifier = Modifier
) {
    val subjects by viewModel.subjectsFlow.collectAsState(initial = emptyList())
    val evaluations by viewModel.evaluationsState.collectAsState()

    val horizontalScrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Sheet Title
        Text(
            text = "FINAL CONSOLIDATED SHEET",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = ExcelGreen,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Description Info
        Text(
            text = "Reproducing the Excel FINAL sheet. Dynamically resizes columns to accommodate all ${subjects.size} subjects.",
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Spreadsheet table with frozen left columns and dynamic right columns
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(0.5.dp, ExcelBorderColor)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Row
                Row(modifier = Modifier.fillMaxWidth()) {
                    // Frozen Left portion
                    Row(modifier = Modifier.background(ExcelGreen)) {
                        ExcelHeaderCell("S.No.", 50.dp)
                        ExcelHeaderCell("Roll No.", 80.dp)
                        ExcelHeaderCell("Name", 140.dp)
                    }

                    // Dynamically generated right columns
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(horizontalScrollState)
                            .background(ExcelGreen)
                    ) {
                        subjects.forEach { subject ->
                            ExcelHeaderCell(subject.name, 80.dp)
                        }
                        ExcelHeaderCell("Grand Total", 100.dp)
                        ExcelHeaderCell("Percentage", 95.dp)
                        ExcelHeaderCell("PASS / FAIL", 95.dp)
                        ExcelHeaderCell("Remarks", 160.dp)
                    }
                }

                // Data Rows
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    itemsIndexed(evaluations) { index, eval ->
                        val isAlternate = index % 2 != 0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Frozen Left Portion
                            Row {
                                ExcelDataCell(
                                    text = (index + 1).toString(),
                                    width = 50.dp,
                                    isAlternate = isAlternate,
                                    alternateColor = ExcelLightBlue,
                                    textAlign = TextAlign.Center
                                )
                                ExcelDataCell(
                                    text = eval.student.rollNo,
                                    width = 80.dp,
                                    isAlternate = isAlternate,
                                    fontWeight = FontWeight.Medium,
                                    alternateColor = ExcelLightBlue,
                                    textAlign = TextAlign.Center
                                )
                                ExcelDataCell(
                                    text = eval.student.name,
                                    width = 140.dp,
                                    isAlternate = isAlternate,
                                    alternateColor = ExcelLightBlue
                                )
                            }

                            // Dynamic Scrollable Portion
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(horizontalScrollState)
                            ) {
                                // Subject Marks
                                subjects.forEach { subject ->
                                    val total = eval.subjectTotals[subject.id] ?: 0.0
                                    val isAb = eval.subjectAbsent[subject.id] ?: false
                                    val text = if (isAb) "AB" else total.toString()
                                    ExcelDataCell(
                                        text = text,
                                        width = 80.dp,
                                        isAlternate = isAlternate,
                                        textColor = if (isAb) Color(0xFFD84315) else Color.Black,
                                        alternateColor = ExcelLightBlue,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                // Grand Total
                                ExcelDataCell(
                                    text = eval.grandTotal.toString(),
                                    width = 100.dp,
                                    isAlternate = isAlternate,
                                    fontWeight = FontWeight.Bold,
                                    alternateColor = ExcelLightBlue,
                                    textAlign = TextAlign.Center
                                )

                                // Percentage
                                ExcelDataCell(
                                    text = String.format("%.1f%%", eval.percentage),
                                    width = 95.dp,
                                    isAlternate = isAlternate,
                                    fontWeight = FontWeight.Medium,
                                    alternateColor = ExcelLightBlue,
                                    textAlign = TextAlign.Center
                                )

                                // PASS / FAIL
                                val isPass = eval.passFail == "PASS"
                                ExcelDataCell(
                                    text = eval.passFail,
                                    width = 95.dp,
                                    isAlternate = isAlternate,
                                    fontWeight = FontWeight.Bold,
                                    textColor = if (isPass) Color(0xFF388E3C) else Color(0xFFD32F2F),
                                    alternateColor = ExcelLightBlue,
                                    textAlign = TextAlign.Center
                                )

                                // Remarks
                                ExcelDataCell(
                                    text = eval.remark,
                                    width = 160.dp,
                                    isAlternate = isAlternate,
                                    alternateColor = ExcelLightBlue
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
