package com.example.presentation.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Premium gradient-styled DatePickerDialog overlay displaying a modern Material 3 calendar
 * enclosed in a card outlined with the multi-colored Savix brand gradient.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavixDatePickerDialog(
    initialDateStr: String?,
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val initialMillis = remember(initialDateStr) {
        if (!initialDateStr.isNullOrEmpty()) {
            try {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                sdf.parse(initialDateStr)?.time
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis ?: System.currentTimeMillis()
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = SavixSurfaceElevated),
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, SavixBrandGradient, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Gradient Title Header Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(SavixBrandGradient, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "select calendar date",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        style = SavixTextStyle.labelCaps
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                DatePicker(
                    state = datePickerState,
                    showModeToggle = false,
                    colors = DatePickerDefaults.colors(
                        containerColor = Color.Transparent,
                        titleContentColor = SavixTextPrimary,
                        headlineContentColor = SavixTextPrimary,
                        weekdayContentColor = SavixTextSecondary,
                        subheadContentColor = SavixTextSecondary,
                        navigationContentColor = SavixTextPrimary,
                        yearContentColor = SavixTextPrimary,
                        selectedYearContentColor = Color.White,
                        selectedYearContainerColor = SavixPrimary,
                        selectedDayContainerColor = SavixPrimary,
                        selectedDayContentColor = Color.White,
                        todayContentColor = SavixPrimary,
                        todayDateBorderColor = SavixPrimary
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("cancel", color = SavixTextSecondary, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            val selectedMillis = datePickerState.selectedDateMillis
                            if (selectedMillis != null) {
                                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                                sdf.timeZone = TimeZone.getTimeZone("UTC")
                                val formattedDate = sdf.format(Date(selectedMillis))
                                onDateSelected(formattedDate)
                            }
                            onDismiss()
                        }
                    ) {
                        Text("select", color = SavixPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
