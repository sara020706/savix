package com.example.presentation.widgets

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*

/**
 * Brand Top App Bar implementation configured with custom Savix surface styling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavixAppBar(
    title: String,
    actions: @Composable RowScope.() -> Unit = {},
    navigationIcon: @Composable () -> Unit = {},
    modifier: Modifier = Modifier
) {
    TopAppBar(
        title = {
            Text(
                text = title.lowercase(),
                style = MaterialTheme.typography.titleMedium,
                color = SavixTextBright
            )
        },
        navigationIcon = navigationIcon,
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.White.copy(alpha = 0.75f),
            titleContentColor = SavixTextBright,
            actionIconContentColor = SavixTextSecondary,
            navigationIconContentColor = SavixTextSecondary
        ),
        modifier = modifier.drawBehind {
            val strokeWidth = 1.dp.toPx()
            val y = size.height - strokeWidth / 2
            drawLine(
                color = SavixCardBorder,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = strokeWidth
            )
        }
    )
}
