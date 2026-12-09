package com.example.focusflow.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.focusflow.ui.subjects.parseColor
import com.example.focusflow.ui.theme.FocusFlowTheme

/** Round marker in a subject's colour ([hex] is `#RRGGBB`); grey when there is no subject. Decorative. */
@Composable
fun SubjectDot(hex: String?, modifier: Modifier = Modifier, size: Dp = 12.dp) {
    Spacer(modifier.size(size).background(hex?.let(::parseColor) ?: Color.Gray, CircleShape))
}

@PreviewLightDark
@Composable
private fun SubjectDotPreview() = FocusFlowTheme {
    Row {
        SubjectDot("#4A90E2")
        SubjectDot("#D0021B", size = 20.dp)
        SubjectDot(null)
    }
}
