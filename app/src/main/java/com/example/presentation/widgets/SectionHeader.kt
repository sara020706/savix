package com.example.presentation.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*

/**
 * Reusable section heading label designed around labelCaps constraints: UPPERCASE, bold, spaced out, muted color support.
 * Enhanced with a subtle Gemini vertical indicator pill.
 */
@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(top = 24.dp, bottom = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(end = 8.dp)
                .size(width = 4.dp, height = 12.dp)
                .background(GeminiGradient, RoundedCornerShape(2.dp))
        )
        Text(
            text = text.uppercase(),
            style = SavixTextStyle.labelCaps,
            color = SavixTextSecondary
        )
    }
}

