package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Student
import com.example.ui.ResultViewModel
import com.example.ui.components.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasterListScreen(
    viewModel: ResultViewModel,
    modifier: Modifier = Modifier
) {
    val students by viewModel.studentsFlow.collectAsState(initial = emptyList())
    
    var rollNoInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }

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

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Form to add student
        Card(
            colors = CardDefaults.cardColors(containerColor = ExcelLightGreen),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Add New Student",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = ExcelGreen,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = rollNoInput,
                        onValueChange = { rollNoInput = it },
                        label = { Text("Roll No", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(0.3f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ExcelGreen,
                            focusedLabelColor = ExcelGreen
                        )
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Student Name", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(0.5f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ExcelGreen,
                            focusedLabelColor = ExcelGreen
                        )
                    )
                    Button(
                        onClick = {
                            viewModel.addStudent(rollNoInput, nameInput)
                            rollNoInput = ""
                            nameInput = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ExcelGreen),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.height(56.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add")
                    }
                }
            }
        }

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search by name or roll number...", fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ExcelGreen) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ExcelGreen
            )
        )

        // Sheet Header Table Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ExcelGreen)
        ) {
            ExcelHeaderCell("S.No.", 60.dp)
            ExcelHeaderCell("Roll No", 100.dp)
            ExcelHeaderCell("Student Name", 180.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .background(ExcelGreen)
                    .border(0.5.dp, ExcelBorderColor)
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Actions",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }

        // Student Data Rows
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            itemsIndexed(filteredStudents) { index, student ->
                val isAlternate = index % 2 != 0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExcelDataCell(
                        text = (index + 1).toString(),
                        width = 60.dp,
                        isAlternate = isAlternate
                    )
                    ExcelDataCell(
                        text = student.rollNo,
                        width = 100.dp,
                        isAlternate = isAlternate,
                        fontWeight = FontWeight.Medium
                    )
                    ExcelDataCell(
                        text = student.name,
                        width = 180.dp,
                        isAlternate = isAlternate
                    )
                    
                    // Action Cell (Delete student)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .background(if (isAlternate) ExcelAlternateRow else Color.White)
                            .border(0.5.dp, ExcelBorderColor),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = { viewModel.deleteStudent(student) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = Color(0xFFC62828),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
