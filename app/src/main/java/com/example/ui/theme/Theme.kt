package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkGreenColorScheme =
    darkColorScheme(
        primary = GreenPrimary,
        onPrimary = GreenOnPrimary,
        primaryContainer = GreenContainer,
        onPrimaryContainer = GreenOnContainer,
        secondary = MintSecondary,
        onSecondary = MintOnSecondary,
        secondaryContainer = MintContainer,
        onSecondaryContainer = MintOnContainer,
        tertiary = CoralTertiary,
        onTertiary = CoralOnTertiary,
        tertiaryContainer = CoralContainer,
        onTertiaryContainer = CoralOnContainer,
        background = CanvasDark,
        onBackground = InkDarkPrimary,
        surface = SurfaceDark,
        onSurface = InkDarkPrimary,
        surfaceVariant = SurfaceSubtleDark,
        onSurfaceVariant = InkDarkSecondary,
        surfaceContainerLowest = CanvasDark,
        surfaceContainerLow = SurfaceDark,
        surfaceContainer = SurfaceSubtleDark,
        surfaceContainerHigh = SurfaceElevatedDark,
        outline = OutlineDark,
        outlineVariant = OutlineDark,
        error = DangerRed,
        onError = Color(0xFF3B080C),
        errorContainer = DangerSoft,
        onErrorContainer = Color(0xFFFECACA),
    )

private val LightGreenColorScheme =
    lightColorScheme(
        primary = Color(0xFF0D7A58),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDFF4EC),
        onPrimaryContainer = Color(0xFF08593F),
        secondary = Color(0xFF0F5E63),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE6F2F3),
        onSecondaryContainer = Color(0xFF0A474B),
        tertiary = Color(0xFFD97706),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFEF3C7),
        onTertiaryContainer = Color(0xFF451A03),
        background = CanvasLight,
        onBackground = InkPrimary,
        surface = SurfaceWhite,
        onSurface = InkPrimary,
        surfaceVariant = SurfaceSubtle,
        onSurfaceVariant = InkSecondary,
        outline = Color(0xFFD2E6DC),
        outlineVariant = Color(0xFFD2E6DC),
        error = Color(0xFFDC2626),
        errorContainer = Color(0xFFFEE2E2),
    )

val AppShapes =
    Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(30.dp),
    )

@Composable
fun SscPrepTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkGreenColorScheme else LightGreenColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
