package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Default Dark Mode + Emerald/Mint Green Minimalist Theme (matching index.html dark+mint)
val GreenPrimary = Color(0xFF2DD4BF)
val GreenOnPrimary = Color(0xFF042F2E)
val GreenContainer = Color(0xFF123532)
val GreenOnContainer = Color(0xFF5EEAD4)

val MintSecondary = Color(0xFF10B981)
val MintOnSecondary = Color(0xFF022C22)
val MintContainer = Color(0xFF0F2E26)
val MintOnContainer = Color(0xFF6EE7B7)

val CoralTertiary = Color(0xFFF59E0B)
val CoralOnTertiary = Color(0xFF2B1800)
val CoralContainer = Color(0xFF332612)
val CoralOnContainer = Color(0xFFFDE68A)

// Keep legacy Indigo aliases mapped to the green theme so existing imports stay cohesive
val IndigoPrimary = GreenPrimary
val IndigoOnPrimary = GreenOnPrimary
val IndigoContainer = GreenContainer
val IndigoOnContainer = GreenOnContainer

// Dark Surfaces
val CanvasDark = Color(0xFF0D1117)
val SurfaceDark = Color(0xFF161B22)
val SurfaceSubtleDark = Color(0xFF1F2630)
val SurfaceElevatedDark = Color(0xFF232B36)
val InkDarkPrimary = Color(0xFFF0F6FC)
val InkDarkSecondary = Color(0xFF9EAAB8)
val OutlineDark = Color(0xFF2B333F)

// Light fallback surfaces
val CanvasLight = Color(0xFFF3F9F6)
val SurfaceWhite = Color(0xFFFFFFFF)
val SurfaceSubtle = Color(0xFFE7F3ED)
val InkPrimary = Color(0xFF11241D)
val InkSecondary = Color(0xFF3E594E)
val OutlineSoft = OutlineDark

// Semantic status colors (tuned for dark green canvas)
val SuccessGreen = Color(0xFF22C55E)
val SuccessSoft = Color(0xFF122F22)
val WarningAmber = Color(0xFFFBBF24)
val WarningSoft = Color(0xFF312714)
val DangerRed = Color(0xFFF87171)
val DangerSoft = Color(0xFF35191D)
