package com.example.focusflow.ui.theme

import androidx.compose.ui.unit.dp

// Spacing scale on a 4pt grid. Use these instead of hard-coded dp values so
// screens share one rhythm — lists, paddings and gaps drift apart otherwise.
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp

    val screenH = xl   // horizontal screen margin
    val section = lg   // gap between sections in a scrolling screen
}

// Elevation is tonal in Material 3: it is expressed through the surfaceContainer*
// roles in the color scheme (see Theme.kt), not shadows. Screens should stack
// surfaceContainerLowest -> Low -> Container -> High -> Highest to lift content.