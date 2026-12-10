package com.example.focusflow.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Tonal elevation ladder: background (lowest) -> raised -> card -> menu -> overlay.
private val DarkScheme = darkColorScheme(
    primary = Violet, onPrimary = Color.White,
    primaryContainer = VioletDeep, onPrimaryContainer = VioletBright,
    secondary = Cyan, onSecondary = Color(0xFF04222A),
    secondaryContainer = CyanDeep, onSecondaryContainer = CyanSoft,
    tertiary = VioletBright, onTertiary = Canvas,
    tertiaryContainer = VioletDeep, onTertiaryContainer = VioletBright,
    background = Canvas, onBackground = Fog,
    surface = Canvas, onSurface = Fog,
    surfaceVariant = CanvasRaised, onSurfaceVariant = FogSecondary,
    surfaceContainerLowest = Canvas,
    surfaceContainerLow = CanvasRaised,
    surfaceContainer = CanvasElevated,
    surfaceContainerHigh = CanvasHigh,
    surfaceContainerHighest = CanvasHighest,
    outline = OutlineDark, outlineVariant = HairlineDark,
    error = Signal, onError = Color(0xFF2B0809),
    errorContainer = SignalDeep, onErrorContainer = SignalSoft,
)

private val LightScheme = lightColorScheme(
    primary = VioletLight, onPrimary = Color.White,
    primaryContainer = VioletLightContainer, onPrimaryContainer = Color(0xFF2A0A66),
    secondary = CyanLight, onSecondary = Color.White,
    secondaryContainer = CyanLightContainer, onSecondaryContainer = Color(0xFF063C4A),
    tertiary = Violet, onTertiary = Color.White,
    tertiaryContainer = VioletLightContainer, onTertiaryContainer = Color(0xFF2A0A66),
    background = Paper, onBackground = Ink,
    surface = Paper, onSurface = Ink,
    surfaceVariant = PaperRaised, onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = PaperRaised,
    surfaceContainer = PaperRaised,
    surfaceContainerHigh = PaperHigh,
    surfaceContainerHighest = PaperHigh,
    outline = OutlineInk, outlineVariant = Hairline,
    error = SignalLight, onError = Color.White,
    errorContainer = SignalLightContainer, onErrorContainer = SignalLight,
)

@Composable
fun FocusFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Off by default: the wallpaper palette would replace the brand. Android 12+ only.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkScheme
        else -> LightScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = FocusFlowShapes,
        typography = Typography,
        content = content
    )
}