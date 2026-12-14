package com.example.focusflow.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/** Provided by [AuroraGlassRoot]; glass surfaces sample it with [Modifier.glass]. */
val LocalHazeState = staticCompositionLocalOf<HazeState> {
    error("LocalHazeState missing — wrap the screen in AuroraGlassRoot.")
}

/**
 * The glassmorphism scaffold: a near-black canvas with bright teal/aqua glows that the
 * frosted surfaces refract. Wrap each screen's content so [Modifier.glass] can blur it.
 */
@Composable
fun AuroraGlassRoot(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val hazeState = rememberHazeState()
    val glow = MaterialTheme.colorScheme
    Box(
        modifier
            .fillMaxSize()
            .hazeSource(hazeState)
            .background(MaterialTheme.colorScheme.background)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(glow.primary.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(size.width * 0.10f, size.height * 0.02f),
                        radius = size.maxDimension * 0.50f,
                    ),
                )
                drawRect(
                    Brush.radialGradient(
                        listOf(glow.secondary.copy(alpha = 0.13f), Color.Transparent),
                        center = Offset(size.width * 1.00f, size.height * 0.20f),
                        radius = size.maxDimension * 0.45f,
                    ),
                )
                drawRect(
                    Brush.radialGradient(
                        listOf(glow.primary.copy(alpha = 0.09f), Color.Transparent),
                        center = Offset(size.width * 0.55f, size.height * 1.02f),
                        radius = size.maxDimension * 0.55f,
                    ),
                )
            },
    ) {
        CompositionLocalProvider(LocalHazeState provides hazeState) {
            content()
        }
    }
}

/**
 * Frosted-glass treatment for a surface: blur the aurora behind + a light frost tint + hairline.
 * Kept translucent (not the opaque "material" styles) so the glow actually refracts through.
 */
@Composable
fun Modifier.glass(
    shape: Shape = MaterialTheme.shapes.large,
): Modifier {
    val hazeState = LocalHazeState.current
    return this
        .hazeEffect(
            hazeState,
            style = HazeStyle(
                backgroundColor = Color.Transparent,
                tint = HazeTint(Color.White.copy(alpha = 0.16f)),
                blurRadius = 26.dp,
                noiseFactor = 0.06f,
            ),
        )
        .clip(shape)
        .background(
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.13f),
                0.5f to Color.White.copy(alpha = 0.05f),
                1f to Color.White.copy(alpha = 0.03f),
            ),
            shape,
        )
        .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
}