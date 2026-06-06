package com.example.presentation.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun SavixLogo(
    modifier: Modifier = Modifier,
    showText: Boolean = true
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        // Shield Canvas
        Canvas(
            modifier = Modifier
                .size(120.dp)
                .padding(8.dp)
        ) {
            val w = size.width
            val h = size.height

            // 1. Draw Green Bottom-Left curve
            val greenPath = Path().apply {
                moveTo(w * 0.15f, h * 0.40f)
                cubicTo(w * 0.15f, h * 0.65f, w * 0.35f, h * 0.85f, w * 0.50f, h * 0.90f)
                cubicTo(w * 0.50f, h * 0.90f, w * 0.45f, h * 0.75f, w * 0.45f, h * 0.60f)
            }
            drawPath(
                path = greenPath,
                color = GoogleGreen,
                style = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // 2. Draw Red Right curve
            val redPath = Path().apply {
                moveTo(w * 0.50f, h * 0.12f)
                cubicTo(w * 0.65f, h * 0.15f, w * 0.85f, h * 0.25f, w * 0.85f, h * 0.40f)
                cubicTo(w * 0.85f, h * 0.65f, w * 0.65f, h * 0.85f, w * 0.50f, h * 0.90f)
            }
            drawPath(
                path = redPath,
                color = GoogleRed,
                style = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // 3. Draw Blue Top-Left curve
            val bluePath = Path().apply {
                moveTo(w * 0.50f, h * 0.12f)
                cubicTo(w * 0.35f, h * 0.15f, w * 0.15f, h * 0.25f, w * 0.15f, h * 0.40f)
                cubicTo(w * 0.15f, h * 0.40f, w * 0.30f, h * 0.45f, w * 0.45f, h * 0.35f)
                cubicTo(w * 0.55f, h * 0.28f, w * 0.55f, h * 0.20f, w * 0.50f, h * 0.12f)
            }
            drawPath(
                path = bluePath,
                color = GoogleBlue,
                style = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // 4. Draw Yellow Winding arrow path
            val yellowPath = Path().apply {
                moveTo(w * 0.30f, h * 0.60f)
                cubicTo(w * 0.35f, h * 0.45f, w * 0.55f, h * 0.40f, w * 0.65f, h * 0.45f)
                cubicTo(w * 0.70f, h * 0.48f, w * 0.72f, h * 0.52f, w * 0.70f, h * 0.60f)
                cubicTo(w * 0.68f, h * 0.70f, w * 0.55f, h * 0.80f, w * 0.45f, h * 0.60f)
            }
            drawPath(
                path = yellowPath,
                color = GoogleYellow,
                style = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Draw arrowhead for the yellow winding path
            val arrowPath = Path().apply {
                moveTo(w * 0.60f, h * 0.25f)
                lineTo(w * 0.75f, h * 0.30f)
                lineTo(w * 0.70f, h * 0.45f)
            }
            drawPath(
                path = arrowPath,
                color = GoogleYellow,
                style = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        if (showText) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "savix",
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                color = SavixTextPrimary,
                letterSpacing = (-1.5).sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
