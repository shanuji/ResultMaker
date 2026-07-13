package com.example.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Color definitions matching Excel-like design
val ExcelGreen = Color(0xFF1B5E20)
val ExcelLightGreen = Color(0xFFE8F5E9)
val ExcelAlternateRow = Color(0xFFF1F8E9)
val ExcelLightBlue = Color(0xFFEBF3FC)
val ExcelBorderColor = Color(0xFFB0BEC5)
val ExcelWarningColor = Color(0xFFFFCDD2)

@Composable
fun ExcelHeaderCell(
    text: String,
    width: Dp,
    modifier: Modifier = Modifier,
    backgroundColor: Color = ExcelGreen,
    textColor: Color = Color.White,
    fontSize: androidx.compose.ui.unit.TextUnit = 11.sp
) {
    Box(
        modifier = modifier
            .width(width)
            .height(34.dp)
            .background(backgroundColor)
            .border(0.5.dp, ExcelBorderColor)
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
fun ExcelDataCell(
    text: String,
    width: Dp,
    modifier: Modifier = Modifier,
    isAlternate: Boolean = false,
    textColor: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    isWarning: Boolean = false,
    onClick: (() -> Unit)? = null,
    alternateColor: Color = ExcelAlternateRow,
    fontSize: androidx.compose.ui.unit.TextUnit = 11.sp,
    height: Dp = 36.dp,
    textAlign: TextAlign = TextAlign.Start
) {
    val backgroundColor = when {
        isWarning -> ExcelWarningColor
        isAlternate -> alternateColor
        else -> Color.White
    }

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .background(backgroundColor)
            .border(0.5.dp, ExcelBorderColor)
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = if (textAlign == TextAlign.Center) Alignment.Center else Alignment.CenterStart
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
fun ExcelEditableCell(
    value: String,
    width: Dp,
    onValueChange: (String) -> Unit,
    maxLimit: Double,
    modifier: Modifier = Modifier,
    isAlternate: Boolean = false,
    alternateColor: Color = ExcelAlternateRow,
    fontSize: androidx.compose.ui.unit.TextUnit = 11.sp
) {
    var isEditing by remember { mutableStateOf(false) }
    var tempValue by remember(value) { mutableStateOf(value) }
    
    val numericVal = tempValue.toDoubleOrNull()
    val isInvalid = tempValue.isNotBlank() && 
            !tempValue.equals("AB", ignoreCase = true) && 
            (numericVal == null || numericVal < 0 || numericVal > maxLimit)

    val backgroundColor = when {
        isInvalid -> ExcelWarningColor
        isEditing -> Color(0xFFFFF9C4) // Yellow highlight when editing
        isAlternate -> alternateColor
        else -> Color.White
    }

    Box(
        modifier = modifier
            .width(width)
            .height(36.dp)
            .background(backgroundColor)
            .border(if (isEditing) 1.5.dp else 0.5.dp, if (isEditing) ExcelGreen else ExcelBorderColor)
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isEditing) {
            BasicTextField(
                value = tempValue,
                onValueChange = {
                    tempValue = it
                    // Auto-uppercase "ab" to "AB"
                    if (it.trim().equals("ab", ignoreCase = true)) {
                        onValueChange("AB")
                    } else if (it.trim().isNotBlank()) {
                        val num = it.toDoubleOrNull()
                        if (num != null && num >= 0 && num <= maxLimit) {
                            onValueChange(it.trim())
                        } else {
                            onValueChange(it.trim()) // Let them correct it, UI displays warning
                        }
                    } else {
                        onValueChange("")
                    }
                },
                textStyle = TextStyle(
                    fontSize = fontSize,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium,
                    color = if (isInvalid) Color.Red else Color.Black
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        innerTextField()
                    }
                }
            )

            // Outside click can trigger dismissal
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { isEditing = false }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { isEditing = true },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = value.ifBlank { "-" },
                    color = when {
                        isInvalid -> Color.Red
                        value.equals("AB", ignoreCase = true) -> Color(0xFFD84315)
                        else -> Color.Black
                    },
                    fontWeight = if (value.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                    fontSize = fontSize,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
