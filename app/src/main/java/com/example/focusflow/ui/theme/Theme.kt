package com.example.focusflow.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = InkBlueLight, onPrimary = Night,
    primaryContainer = InkBlueContainerDark, onPrimaryContainer = Chalk,
    secondary = ChalkSecondary, secondaryContainer = NightHigh, onSecondaryContainer = Chalk,
    tertiary = ChalkSecondary, tertiaryContainer = NightHigh, onTertiaryContainer = Chalk,
    background = Night, onBackground = Chalk, surface = Night, onSurface = Chalk,
    surfaceVariant = NightRaised, onSurfaceVariant = ChalkSecondary,
    surfaceContainerLowest = Night, surfaceContainerLow = NightRaised, surfaceContainer = NightRaised,
    surfaceContainerHigh = NightHigh, surfaceContainerHighest = NightHigh,
    outline = ChalkSecondary, outlineVariant = NightHairline,
    error = SignalLight, onError = Night, errorContainer = SignalContainerDark, onErrorContainer = SignalLight,
)

private val LightColorScheme = lightColorScheme(
    primary = InkBlue, onPrimary = Paper,
    primaryContainer = InkBlueContainer, onPrimaryContainer = InkBlue,
    secondary = InkSecondary, secondaryContainer = PaperHigh, onSecondaryContainer = Ink,
    tertiary = InkSecondary, tertiaryContainer = PaperHigh, onTertiaryContainer = Ink,
    background = Paper, onBackground = Ink, surface = Paper, onSurface = Ink,
    surfaceVariant = PaperRaised, onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = Paper, surfaceContainerLow = PaperRaised, surfaceContainer = PaperRaised,
    surfaceContainerHigh = PaperHigh, surfaceContainerHighest = PaperHigh,
    outline = InkSecondary, outlineVariant = Hairline,
    error = Signal, onError = Paper, errorContainer = SignalContainer, onErrorContainer = Signal,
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

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}