package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

/**
 * Custom dark color scheme override designed for Savix premium dark appearance.
 */
private val SavixColorScheme = darkColorScheme(
    primary = SavixPrimary,
    onPrimary = SavixTextOnPrimary,
    primaryContainer = SavixPrimaryDark,
    onPrimaryContainer = SavixTextBright,
    secondary = SavixTextSecondary,
    onSecondary = SavixTextPrimary,
    background = SavixBackground,
    onBackground = SavixTextPrimary,
    surface = SavixSurface,
    onSurface = SavixTextPrimary,
    surfaceVariant = SavixSurfaceElevated,
    onSurfaceVariant = SavixTextBright,
    outline = SavixCardBorder,
    error = SavixError
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force dark theme only as requested
    dynamicColor: Boolean = false, // Force custom theme instead of dynamic OS tokens
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SavixColorScheme,
        typography = Typography,
        content = content
    )
}
