package com.example.presentation.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

/**
 * Custom capsule badge representing bills settlement status (PAID, UNPAID, or OVERDUE).
 */
@Composable
fun StatusPill(
    status: String,
    modifier: Modifier = Modifier
) {
    val cleanStatus = status.lowercase().trim()

    val bgColor = when (cleanStatus) {
        "paid" -> SavixStatusPaid
        "overdue" -> SavixStatusOverdue
        else -> Color.Transparent
    }

    val textColor = when (cleanStatus) {
        "paid", "overdue" -> Color.White
        else -> SavixTextSecondary
    }

    val borderModifier = if (cleanStatus != "paid" && cleanStatus != "overdue") {
        Modifier.border(1.dp, SavixCardBorder, RoundedCornerShape(9999.dp))
    } else {
        Modifier
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .then(borderModifier)
            .background(bgColor, RoundedCornerShape(9999.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(
            text = status.uppercase(),
            color = textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
    }
}
