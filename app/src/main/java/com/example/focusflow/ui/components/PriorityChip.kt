package com.example.focusflow.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.example.focusflow.domain.model.Priority
import com.example.focusflow.ui.tasks.labelRes
import com.example.focusflow.ui.theme.FocusFlowTheme

/** Small label for a task priority: high stands out, low stays quiet. */
@Composable
fun PriorityChip(priority: Priority, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (priority) {
        Priority.HIGH -> colors.errorContainer to colors.onErrorContainer
        Priority.MEDIUM -> colors.secondaryContainer to colors.onSecondaryContainer
        Priority.LOW -> colors.surfaceVariant to colors.onSurfaceVariant
    }
    Surface(modifier, shape = RoundedCornerShape(8.dp), color = container, contentColor = content) {
        Text(
            stringResource(priority.labelRes),
            Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@PreviewLightDark
@Composable
private fun PriorityChipPreview() = FocusFlowTheme(dynamicColor = false) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Priority.entries.forEach { PriorityChip(it) }
    }
}
