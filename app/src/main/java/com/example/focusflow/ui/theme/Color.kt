package com.example.focusflow.ui.theme

import androidx.compose.ui.graphics.Color

// Monochrome palette: black canvas, white accent, greys only.
// The lone exception is Signal (red), kept for overdue/error legibility.

// --- Dark surfaces (the hero) ---
val Canvas = Color(0xFF0A0A0A)          // background / deepest surface
val CanvasRaised = Color(0xFF141414)    // surfaceContainerLow
val CanvasElevated = Color(0xFF1B1B1B)  // surfaceContainer (cards)
val CanvasHigh = Color(0xFF232323)      // surfaceContainerHigh (menus)
val CanvasHighest = Color(0xFF2B2B2B)   // surfaceContainerHighest (overlays)

// --- Dark text ---
val Fog = Color(0xFFF5F5F5)             // primary text
val FogSecondary = Color(0xFFA1A1A1)    // secondary text

// --- Dark lines ---
val HairlineDark = Color(0xFF2A2A2A)    // hairlines / dividers
val OutlineDark = Color(0xFF3D3D3D)     // outlines / borders

// --- Monochrome accents ---
val White = Color(0xFFFFFFFF)           // primary (accent / selected)
val SoftWhite = Color(0xFFE3E3E3)       // on-primary-container / selected states
val GreyDeep = Color(0xFF2A2A2A)        // primaryContainer
val Grey = Color(0xFFB2B2B2)            // secondary
val GreyDeep2 = Color(0xFF2E2E2E)       // secondaryContainer
val GreySoft = Color(0xFFE3E3E3)        // on-secondary-container

// --- Signal: error / overdue (kept, not monochrome, for legibility) ---
val Signal = Color(0xFFFF6B6B)          // error (dark)
val SignalDeep = Color(0xFF3D1517)      // errorContainer (dark)
val SignalSoft = Color(0xFFFFD9D4)      // on-error-container (dark)

// --- Light surfaces ---
val Paper = Color(0xFFFFFFFF)           // background
val PaperRaised = Color(0xFFF0F0F0)     // surfaceContainer
val PaperHigh = Color(0xFFE4E4E4)       // surfaceContainerHigh

// --- Light text ---
val Ink = Color(0xFF0F0F0F)             // primary text
val InkSecondary = Color(0xFF5A5A5A)    // secondary text

// --- Light lines ---
val Hairline = Color(0x14000000)        // ~8% black (outlineVariant)
val OutlineInk = Color(0xFF777777)      // outline

// --- Monochrome accents (light) ---
val Black = Color(0xFF111111)             // primary
val GreyLightContainer = Color(0xFFE7E7E7) // primaryContainer
val GreyLight = Color(0xFF555555)         // secondary
val GreyLightContainer2 = Color(0xFFE9E9E9) // secondaryContainer

// --- Signal (light) ---
val SignalLight = Color(0xFFD32F2F)            // error
val SignalLightContainer = Color(0xFFFFE4E0)   // errorContainer