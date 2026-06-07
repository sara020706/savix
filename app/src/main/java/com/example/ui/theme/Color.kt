package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Google Signature Brand Colors
val GoogleBlue = Color(0xFF4285F4)
val GoogleRed = Color(0xFFEA4335)
val GoogleYellow = Color(0xFFFBBC05)
val GoogleGreen = Color(0xFF34A853)

val SavixBrandGradient = Brush.linearGradient(
    colors = listOf(GoogleBlue, GoogleRed, GoogleYellow, GoogleGreen)
)

// Page scaffold background - Clean geometric light theme
val SavixBackground = Color(0xFFF8F9FA)

// Onboarding lock container backgrounds
val SavixSurfaceDim = Color(0xFFFFFFFF)

// Component card backgrounds - White cards with subtle outline
val SavixSurface = Color(0xD9FFFFFF) // 85% opacity White

// Overlays and modals
val SavixSurfaceElevated = Color(0xE6F1F3F4) // 90% opacity

// Rounded icon circles inside details grids - translucent highlight
val SavixIconCircle = Color(0x1F4285F4) // 12% opacity Google Blue

// Brand Accents
val SavixPrimary = Color(0xFF4285F4)
val SavixPrimaryLight = Color(0xFF8AB4F8)
val SavixPrimaryDark = Color(0xFF174EA6)
val SavixPrimaryDarker = Color(0xFF185ABC)

// Typography Palettes - Charcoal pairings
val SavixTextPrimary = Color(0xFF202124) // Charcoal
val SavixTextBright = Color(0xFF202124) // Charcoal
val SavixTextSecondary = Color(0xFF5F6368) // Muted charcoal/gray
val SavixTextMuted = Color(0xFF80868B)
val SavixTextOnPrimary = Color(0xFFFFFFFF)

// Semantic Identifiers - Google colors
val SavixDebit = Color(0xFFEA4335) // Google Red
val SavixDebitLight = Color(0xFFFAD2CF)
val SavixCredit = Color(0xFF34A853) // Google Green
val SavixWarning = Color(0xFFFBBC05) // Google Yellow
val SavixError = Color(0xFFEA4335)

// Outlines
val SavixCardBorder = Color(0x80DADCE0) // 50% opacity
val SavixGreenBorder = Color(0xFFCEEAD6) // Google Green tint border

// Pill metrics
val SavixStatusPaid = Color(0xFF34A853) // Google Green
val SavixStatusOverdue = Color(0xFFEA4335) // Google Red
