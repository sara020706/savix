package com.example.presentation.widgets

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = SavixTextBright
            )
        },
        navigationIcon = navigationIcon,
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = SavixSurface,
            titleContentColor = SavixTextBright,
            actionIconContentColor = SavixTextSecondary,
            navigationIconContentColor = SavixTextSecondary
        ),
        modifier = modifier
    )
}
