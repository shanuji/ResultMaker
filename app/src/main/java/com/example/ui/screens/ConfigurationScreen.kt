package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RemarkRule
import com.example.data.Subject
import com.example.ui.ResultViewModel
import com.example.ui.components.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigurationScreen(
    viewModel: ResultViewModel,
    modifier: Modifier = Modifier
) {
    val subjects by viewModel.subjectsFlow.collectAsState(initial = emptyList())
    val remarkRules by viewModel.remarkRulesFlow.collectAsState(initial = emptyList())

    // Subject Add form state
    var newSubName by remember { mutableStateOf("") }
    var newSubMax by remember { mutableStateOf("100") }
    var newSubPass by remember { mutableStateOf("33") }
    var newSubPassFail by remember { mutableStateOf(true) }
    var newSubPercent by remember { mutableStateOf(true) }
    
    // Components list for the new subject
    var hasTheoryComp by remember { mutableStateOf(true) }
    var hasPracticalComp by remember { mutableStateOf(true) }

    // Remark Rule Form State
    var newRuleMinPct by remember { mutableStateOf("") }
    var newRuleText by remember { mutableStateOf("") }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        Text(
            text = "CONFIGURATION WORKBOOK PANEL",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = ExcelGreen,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // 1. DATABASE MAINTENANCE
        Card(
            colors = CardDefaults.cardColors(containerColor = ExcelLightGreen),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "System Maintenance",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = ExcelGreen,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = "If you want to clear all data and reset to original defaults, click below. This will reload default students, subjects, components, and default remark rules.",
                    fontSize = 12.sp,
                    color = Color.DarkGray,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Button(
                    onClick = { viewModel.clearDatabase() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("RESET DATABASE TO EXCEL DEFAULTS", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 2. ADD NEW SUBJECT
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Add New Subject Sheet",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = ExcelGreen,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                OutlinedTextField(
                    value = newSubName,
                    onValueChange = { newSubName = it },
                    label = { Text("Subject Name (e.g. SOCIAL STUDY)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ExcelGreen)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    OutlinedTextField(
                        value = newSubMax,
                        onValueChange = { newSubMax = it },
                        label = { Text("Max Marks") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ExcelGreen)
                    )
                    OutlinedTextField(
                        value = newSubPass,
                        onValueChange = { newSubPass = it },
                        label = { Text("Passing Marks") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ExcelGreen)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = newSubPassFail,
                        onCheckedChange = { newSubPassFail = it },
                        colors = CheckboxDefaults.colors(checkedColor = ExcelGreen)
                    )
                    Text("Include in Pass/Fail evaluation", fontSize = 13.sp)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Checkbox(
                        checked = newSubPercent,
                        onCheckedChange = { newSubPercent = it },
                        colors = CheckboxDefaults.colors(checkedColor = ExcelGreen)
                    )
                    Text("Include in Grand Total & Percentage calculation", fontSize = 13.sp)
                }

                Text("Assessment Components:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ExcelGreen)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = hasTheoryComp, onCheckedChange = { hasTheoryComp = it }, colors = CheckboxDefaults.colors(checkedColor = ExcelGreen))
                        Text("Theory (80 Marks)", fontSize = 13.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = hasPracticalComp, onCheckedChange = { hasPracticalComp = it }, colors = CheckboxDefaults.colors(checkedColor = ExcelGreen))
                        Text("Practical (20) / Status", fontSize = 13.sp)
                    }
                }

                Button(
                    onClick = {
                        val maxM = newSubMax.toDoubleOrNull() ?: 100.0
                        val passM = newSubPass.toDoubleOrNull() ?: 33.0
                        
                        val comps = mutableListOf<Pair<String, Double>>()
                        if (hasTheoryComp) comps.add("Theory" to 80.0)
                        if (hasPracticalComp) comps.add("Practical" to 20.0)
                        if (comps.isEmpty()) comps.add("Marks" to maxM) // Fallback component

                        viewModel.addSubject(
                            name = newSubName,
                            maxMarks = maxM,
                            passingMarks = passM,
                            includeInPassFail = newSubPassFail,
                            includeInPercentage = newSubPercent,
                            components = comps
                        )
                        newSubName = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) {
                    Text("CREATE SUBJECT SHEET", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 3. SUBJECT LIST & TOGGLES
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Active Subject Sheets",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = ExcelGreen,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                subjects.forEach { subject ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .border(0.5.dp, ExcelBorderColor, RoundedCornerShape(4.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(0.5f)) {
                            Text(text = subject.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(text = "Max: ${subject.maxMarks.toInt()} | Pass: ${subject.passingMarks.toInt()}", fontSize = 11.sp, color = Color.Gray)
                        }

                        // Pass/Fail toggle
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(0.2f)
                        ) {
                            Text("Pass/Fail", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Switch(
                                checked = subject.includeInPassFail,
                                onCheckedChange = {
                                    viewModel.updateSubjectSettings(subject.copy(includeInPassFail = it))
                                },
                                modifier = Modifier.scale(0.6f),
                                colors = SwitchDefaults.colors(checkedThumbColor = ExcelGreen, checkedTrackColor = ExcelLightGreen)
                            )
                        }

                        // Percentage toggle
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(0.2f)
                        ) {
                            Text("Percentage", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Switch(
                                checked = subject.includeInPercentage,
                                onCheckedChange = {
                                    viewModel.updateSubjectSettings(subject.copy(includeInPercentage = it))
                                },
                                modifier = Modifier.scale(0.6f),
                                colors = SwitchDefaults.colors(checkedThumbColor = ExcelGreen, checkedTrackColor = ExcelLightGreen)
                            )
                        }

                        // Delete button
                        IconButton(
                            onClick = { viewModel.deleteSubject(subject) },
                            modifier = Modifier.weight(0.1f)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                        }
                    }
                }
            }
        }

        // 4. REMARK RULES
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Configurable Remark Rules",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = ExcelGreen,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                // Add rule form
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newRuleMinPct,
                        onValueChange = { newRuleMinPct = it },
                        label = { Text("Min %") },
                        singleLine = true,
                        modifier = Modifier.weight(0.3f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ExcelGreen)
                    )
                    OutlinedTextField(
                        value = newRuleText,
                        onValueChange = { newRuleText = it },
                        label = { Text("Remark Text") },
                        singleLine = true,
                        modifier = Modifier.weight(0.5f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ExcelGreen)
                    )
                    IconButton(
                        onClick = {
                            val pct = newRuleMinPct.toDoubleOrNull() ?: 0.0
                            viewModel.addRemarkRule(pct, newRuleText)
                            newRuleMinPct = ""
                            newRuleText = ""
                        },
                        modifier = Modifier.background(ExcelGreen, RoundedCornerShape(4.dp)).size(44.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White)
                    }
                }

                // List rules
                remarkRules.forEach { rule ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .background(ExcelLightGreen, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = ">= ${rule.minPercentage.toInt()}%", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = ExcelGreen, modifier = Modifier.weight(0.3f))
                        Text(text = rule.remark, fontSize = 12.sp, modifier = Modifier.weight(0.6f))
                        IconButton(
                            onClick = { viewModel.deleteRemarkRule(rule) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Gray, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
