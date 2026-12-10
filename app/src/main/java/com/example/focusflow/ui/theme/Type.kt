package com.example.focusflow.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.focusflow.R

// shortcut: variable fonts only apply the weight axis on API 26+; on 24-25 they render at the font's default weight. Add static files if those devices matter.
@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int, weight: Int) =
    Font(res, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

val Sans = FontFamily(variable(R.font.inter_tight, 400), variable(R.font.inter_tight, 500))

/** Figures, dates and scores. Tabular by nature. */
val Mono = FontFamily(variable(R.font.jetbrains_mono, 400), variable(R.font.jetbrains_mono, 500))

private fun sans(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tracking: Double = 0.0) =
    TextStyle(fontFamily = Sans, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = tracking.sp)

// Two weights (400, 500). Hierarchy comes from size and colour.
val Typography = Typography(
    displayLarge = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Normal, fontSize = 72.sp, lineHeight = 80.sp, letterSpacing = (-2).sp),
    displayMedium = sans(45, 52),
    displaySmall = sans(36, 44),
    headlineLarge = sans(32, 40, tracking = -0.5),
    headlineMedium = sans(28, 36, tracking = -0.5),
    headlineSmall = sans(24, 32, tracking = -0.25),
    titleLarge = sans(24, 32, tracking = -0.25),
    titleMedium = sans(16, 24, FontWeight.Medium),
    titleSmall = sans(14, 20, FontWeight.Medium),
    bodyLarge = sans(16, 24),
    bodyMedium = sans(14, 20),
    bodySmall = sans(12, 16),
    labelLarge = sans(14, 20, FontWeight.Medium),
    labelMedium = sans(12, 16, FontWeight.Medium),
    labelSmall = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 16.sp),
)
