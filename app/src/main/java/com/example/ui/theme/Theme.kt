package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * Custom light color scheme override designed for Savix premium light geometric appearance.
 */
private val SavixColorScheme = lightColorScheme(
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
    darkTheme: Boolean = false, // Force light theme as requested
    dynamicColor: Boolean = false, // Force custom theme instead of dynamic OS tokens
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SavixColorScheme,
        typography = Typography,
        content = content
    )
}
