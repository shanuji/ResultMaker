package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.NavigationTab
import com.example.ui.ResultViewModel
import com.example.ui.components.ExcelGreen
import com.example.ui.components.ExcelLightGreen
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    private val viewModel: ResultViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                val context = LocalContext.current
                val currentTab by viewModel.currentTab.collectAsState()
                val subjects by viewModel.subjectsFlow.collectAsState(initial = emptyList())

                // Toast message observer
                LaunchedEffect(Unit) {
                    viewModel.toastMessage.collectLatest { message ->
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        TopAppBar(
                            title = {
                                Text(
                                    text = "ResultMaster",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 20.sp,
                                    color = Color.White
                                )
                            },
                            actions = {
                                // Direct Export button
                                Button(
                                    onClick = { viewModel.exportToExcel(context) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                    modifier = Modifier.padding(end = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FileDownload,
                                        contentDescription = "Export Excel",
                                        tint = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("EXPORT EXCEL", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = ExcelGreen,
                                titleContentColor = Color.White,
                                actionIconContentColor = Color.White
                            )
                        )
                    },
                    bottomBar = {
                        // Horizontal spreadsheet-style Tab Bar representing Excel Sheets!
                        val scrollState = rememberScrollState()
                        Surface(
                            shadowElevation = 8.dp,
                            color = Color(0xFFECEFF1)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(scrollState)
                                    .padding(vertical = 4.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Master List tab
                                FilterChip(
                                    selected = currentTab is NavigationTab.MasterList,
                                    onClick = { viewModel.switchTab(NavigationTab.MasterList) },
                                    label = { Text("Master_List", fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ExcelGreen,
                                        selectedLabelColor = Color.White,
                                        containerColor = Color.White
                                    )
                                )

                                // Subject tabs
                                subjects.forEach { subject ->
                                    val isSelected = currentTab is NavigationTab.SubjectSheet && 
                                            (currentTab as NavigationTab.SubjectSheet).subject.id == subject.id
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { viewModel.switchTab(NavigationTab.SubjectSheet(subject)) },
                                        label = { Text(subject.name) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ExcelGreen,
                                            selectedLabelColor = Color.White,
                                            containerColor = Color.White
                                        )
                                    )
                                }

                                // Summary tab
                                FilterChip(
                                    selected = currentTab is NavigationTab.SummarySheet,
                                    onClick = { viewModel.switchTab(NavigationTab.SummarySheet) },
                                    label = { Text("Summary") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ExcelGreen,
                                        selectedLabelColor = Color.White,
                                        containerColor = Color.White
                                    )
                                )

                                // Final Sheet tab
                                FilterChip(
                                    selected = currentTab is NavigationTab.FinalSheet,
                                    onClick = { viewModel.switchTab(NavigationTab.FinalSheet) },
                                    label = { Text("FINAL", fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ExcelGreen,
                                        selectedLabelColor = Color.White,
                                        containerColor = Color.White
                                    )
                                )

                                // Configurations tab
                                FilterChip(
                                    selected = currentTab is NavigationTab.Configuration,
                                    onClick = { viewModel.switchTab(NavigationTab.Configuration) },
                                    label = { Text("Config Workbook") },
                                    leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color.Gray,
                                        selectedLabelColor = Color.White,
                                        containerColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (val tab = currentTab) {
                            is NavigationTab.MasterList -> {
                                MasterListScreen(viewModel = viewModel)
                            }
                            is NavigationTab.SubjectSheet -> {
                                // Pass the active subject dynamically. Keep screen reactive by finding the refreshed subject from DB list
                                val refreshedSub = subjects.find { it.id == tab.subject.id } ?: tab.subject
                                SubjectSheetScreen(subject = refreshedSub, viewModel = viewModel)
                            }
                            is NavigationTab.SummarySheet -> {
                                SummarySheetScreen(viewModel = viewModel)
                            }
                            is NavigationTab.FinalSheet -> {
                                FinalSheetScreen(viewModel = viewModel)
                            }
                            is NavigationTab.Configuration -> {
                                ConfigurationScreen(viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}
