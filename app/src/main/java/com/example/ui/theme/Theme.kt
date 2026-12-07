package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class QuickQrPalette(
    val canvas: Color,
    val card: Color,
    val cardBorder: Color,
    val inputFill: Color,
    val primaryInk: Color,
    val secondaryInk: Color,
    val primaryActionFill: Color,
    val primaryActionContent: Color,
    val segmentedThumb: Color,
    val segmentedThumbBorder: Color,
    val emerald: Color,
    val error: Color,
    val qrWhite: Color,
    val qrBlack: Color,
    val isDark: Boolean
)

private val LightPalette = QuickQrPalette(
    canvas = LightCanvas,
    card = LightCard,
    cardBorder = LightCardBorder,
    inputFill = LightInputFill,
    primaryInk = LightPrimaryInk,
    secondaryInk = LightSecondaryInk,
    primaryActionFill = LightPrimaryActionFill,
    primaryActionContent = LightPrimaryActionContent,
    segmentedThumb = LightSegmentedThumb,
    segmentedThumbBorder = LightSegmentedThumbBorder,
    emerald = SuccessEmerald,
    error = ErrorCrimson,
    qrWhite = QrCanvasWhite,
    qrBlack = QrModuleBlack,
    isDark = false
)

private val DarkPalette = QuickQrPalette(
    canvas = DarkCanvas,
    card = DarkCard,
    cardBorder = DarkCardBorder,
    inputFill = DarkInputFill,
    primaryInk = DarkPrimaryInk,
    secondaryInk = DarkSecondaryInk,
    primaryActionFill = DarkPrimaryActionFill,
    primaryActionContent = DarkPrimaryActionContent,
    segmentedThumb = DarkSegmentedThumb,
    segmentedThumbBorder = DarkSegmentedThumbBorder,
    emerald = SuccessEmerald,
    error = ErrorCrimson,
    qrWhite = QrCanvasWhite,
    qrBlack = QrModuleBlack,
    isDark = true
)

val LocalQuickQrPalette = staticCompositionLocalOf { LightPalette }

private val QuickQrLightColorScheme = lightColorScheme(
    primary = LightPrimaryActionFill,
    onPrimary = LightPrimaryActionContent,
    background = LightCanvas,
    onBackground = LightPrimaryInk,
    surface = LightCard,
    onSurface = LightPrimaryInk,
    surfaceVariant = LightInputFill,
    onSurfaceVariant = LightSecondaryInk,
    outline = LightCardBorder,
    error = ErrorCrimson,
    onError = Color.White
)

private val QuickQrDarkColorScheme = darkColorScheme(
    primary = DarkPrimaryActionFill,
    onPrimary = DarkPrimaryActionContent,
    background = DarkCanvas,
    onBackground = DarkPrimaryInk,
    surface = DarkCard,
    onSurface = DarkPrimaryInk,
    surfaceVariant = DarkInputFill,
    onSurfaceVariant = DarkSecondaryInk,
    outline = DarkCardBorder,
    error = ErrorCrimson,
    onError = Color.White
)

private val QuickQrShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object QuickQrTheme {
    val palette: QuickQrPalette
        @Composable
        get() = LocalQuickQrPalette.current
}

@Composable
fun QuickQrTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    val colorScheme = if (darkTheme) QuickQrDarkColorScheme else QuickQrLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalQuickQrPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = QuickQrTypography,
            shapes = QuickQrShapes,
            content = content
        )
    }
}
