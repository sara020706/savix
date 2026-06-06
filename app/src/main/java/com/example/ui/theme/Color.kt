package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Gemini Signature Brand Colors
val GeminiBlue = Color(0xFF4285F4)
val GeminiCyan = Color(0xFF22D3EE)
val GeminiPurple = Color(0xFFA855F7)
val GeminiPink = Color(0xFFF43F5E)

val GeminiGradient = Brush.linearGradient(
    colors = listOf(GeminiBlue, GeminiCyan, GeminiPurple, GeminiPink)
)

// Page scaffold background - Ultra-classy cosmic obsidian
val SavixBackground = Color(0xFF080612)

// Onboarding lock container backgrounds
val SavixSurfaceDim = Color(0xFF0F0C1E)

// Component card backgrounds - Frosted glass translucent purple-tinted slate
val SavixSurface = Color(0xBE15112B) // ~75% opacity

// Overlays and modals
val SavixSurfaceElevated = Color(0xDE231E44) // ~87% opacity

// Rounded icon circles inside details grids - translucent highlight
val SavixIconCircle = Color(0x33818CF8) // ~20% opacity indigo

// Brand Accents - Elegant Gemini violet
val SavixPrimary = Color(0xFFA855F7)
val SavixPrimaryLight = Color(0xFFC084FC)
val SavixPrimaryDark = Color(0xFF6B21A8)
val SavixPrimaryDarker = Color(0xFF4C1D95)

// Typography Palettes - soft and bright lavender-white pairing
val SavixTextPrimary = Color(0xFFF1F0FF) // Soft Lavender-White
val SavixTextBright = Color(0xFFFFFFFF)
val SavixTextSecondary = Color(0xFF9E99B3) // Soft grey-purple
val SavixTextMuted = Color(0xFF5E5775)
val SavixTextOnPrimary = Color(0xFFFFFFFF)

// Semantic Identifiers - classy soft shades
val SavixDebit = Color(0xFFFB7185) // Coral Rose
val SavixDebitLight = Color(0xFFFDA4AF)
val SavixCredit = Color(0xFF22D3EE) // Electric Cyan
val SavixWarning = Color(0xFFFBBF24) // Amber Yellow
val SavixError = Color(0xFFEF4444)

// Outlines - elegant translucent glass outline
val SavixCardBorder = Color(0x26F1F0FF) // Thin icy border (15% white)
val SavixGreenBorder = Color(0x3B8B5CF6) // Gentle purple boundary glow

// Pill metrics
val SavixStatusPaid = Color(0xFF06B6D4) // Bright Cyan (Credit accent)
val SavixStatusOverdue = Color(0xFFFB7185) // Soft Rose (Debit accent)

