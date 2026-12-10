package com.example.focusflow.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// One shape language: soft, consistent radii. Material3 components pull these
// from the theme automatically; screens should reference these sizes, not
// invent ad-hoc RoundedCornerShape values.
val FocusFlowShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),   // chips, tiny controls
    small = RoundedCornerShape(12.dp),       // inputs, compact cards
    medium = RoundedCornerShape(16.dp),      // cards, sheets
    large = RoundedCornerShape(20.dp),       // dialogs, prominent cards
    extraLarge = RoundedCornerShape(28.dp),  // FAB, full-screen bodies
    // Buttons/FABs intentionally use Material 3's pill (CornerFull) default for
    // a modern look — do not pass explicit RoundedCornerShape to buttons.
)