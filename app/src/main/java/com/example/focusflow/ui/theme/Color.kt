package com.example.focusflow.ui.theme

import androidx.compose.ui.graphics.Color

// Dark-first palette: near-black navy canvas, vivid violet primary, cyan support.
// Light mode is a paper-side rendering of the same hue family (kept coherent, secondary).

// --- Dark surfaces (the hero) ---
val Canvas = Color(0xFF0B0B12)          // background / deepest surface
val CanvasRaised = Color(0xFF14141D)    // surfaceContainerLow (inputs, bars)
val CanvasElevated = Color(0xFF1A1A25)  // surfaceContainer (cards)
val CanvasHigh = Color(0xFF222230)      // surfaceContainerHigh (menus)
val CanvasHighest = Color(0xFF2A2A3A)   // surfaceContainerHighest (overlays)

// --- Dark text ---
val Fog = Color(0xFFEFEEF7)             // primary text
val FogSecondary = Color(0xFFA8A5BA)    // secondary text

// --- Dark lines ---
val HairlineDark = Color(0xFF262636)    // hairlines / dividers (outlineVariant)
val OutlineDark = Color(0xFF3D3D50)     // outlines / borders

// --- Brand: violet (primary) + cyan (support) ---
val Violet = Color(0xFF8B5CF6)          // primary
val VioletBright = Color(0xFFB9A6FF)    // on-primary-container (dark) / selected states
val VioletDeep = Color(0xFF2C2150)      // primaryContainer (dark)
val Cyan = Color(0xFF22D3EE)            // secondary
val CyanDeep = Color(0xFF0E333C)        // secondaryContainer (dark)
val CyanSoft = Color(0xFFAAF2FF)        // on-secondary-container (dark)

// --- Signal: error / overdue ---
val Signal = Color(0xFFFF7A85)          // error (dark)
val SignalDeep = Color(0xFF4A1D22)      // errorContainer (dark)
val SignalSoft = Color(0xFFFFDAD8)      // on-error-container (dark)

// --- Light surfaces ---
val Paper = Color(0xFFFBFAFC)           // background
val PaperRaised = Color(0xFFF1EEF7)     // surfaceContainer
val PaperHigh = Color(0xFFE8E4F1)       // surfaceContainerHigh

// --- Light text ---
val Ink = Color(0xFF1A1721)             // primary text
val InkSecondary = Color(0xFF5F5A6E)    // secondary text

// --- Light lines ---
val Hairline = Color(0x1A1A1721)        // ~10% ink (outlineVariant)
val OutlineInk = Color(0xFF79748A)      // outline

// --- Brand (light) ---
val VioletLight = Color(0xFF7C3AED)            // primary
val VioletLightContainer = Color(0xFFEDE6FF)   // primaryContainer
val CyanLight = Color(0xFF0891B2)              // secondary
val CyanLightContainer = Color(0xFFDCF7FF)     // secondaryContainer

// --- Signal (light) ---
val SignalLight = Color(0xFFC62828)            // error
val SignalLightContainer = Color(0xFFFFE4E0)   // errorContainer