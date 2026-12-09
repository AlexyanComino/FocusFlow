package com.example.focusflow.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusflow.R
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.ui.components.SubjectDot
import com.example.focusflow.ui.subjects.parseColor
import com.example.focusflow.ui.tasks.formatDuration
import java.time.DayOfWeek
import java.time.format.TextStyle

/** Minutes worked per day, Monday first. Shows a message when there is nothing to plot. */
@Composable
fun WeekBarChart(dailyMinutes: List<Int>, modifier: Modifier = Modifier) {
    if (dailyMinutes.all { it == 0 }) {
        Text(stringResource(R.string.stats_no_data))
        return
    }
    val max = dailyMinutes.max().toFloat()
    val color = MaterialTheme.colorScheme.primary
    val locale = LocalConfiguration.current.locales[0]
    val description = dailyMinutes.mapIndexed { i, m ->
        "${DayOfWeek.of(i + 1).getDisplayName(TextStyle.FULL, locale)}: ${m} min"
    }.joinToString(", ")
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(140.dp).semantics { contentDescription = description }) {
            val slot = size.width / dailyMinutes.size
            val barWidth = slot * 0.6f
            dailyMinutes.forEachIndexed { i, m ->
                val h = size.height * (m / max)
                drawRoundRect(
                    color, Offset(i * slot + (slot - barWidth) / 2, size.height - h), Size(barWidth, h),
                    CornerRadius(6.dp.toPx()),
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            dailyMinutes.forEachIndexed { i, m ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(DayOfWeek.of(i + 1).getDisplayName(TextStyle.SHORT, locale), fontSize = 11.sp)
                    Text(if (m == 0) "" else "${m}m", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Stacked bar of time worked per subject, with a legend. */
@Composable
fun SubjectBreakdown(minutesBySubject: Map<String?, Int>, subjects: List<Subject>) {
    val entries = minutesBySubject.filterValues { it > 0 }.entries.sortedByDescending { it.value }
    if (entries.isEmpty()) {
        Text(stringResource(R.string.stats_no_data))
        return
    }
    val total = entries.sumOf { it.value }.toFloat()
    val none = stringResource(R.string.subject_none)
    fun colorOf(id: String?) = subjects.firstOrNull { it.id == id }?.color?.let(::parseColor) ?: Color.Gray
    Row(Modifier.fillMaxWidth().height(20.dp)) {
        entries.forEach { (id, m) -> Box(Modifier.weight(m / total).height(20.dp).background(colorOf(id))) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        entries.forEach { (id, m) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                SubjectDot(subjects.firstOrNull { it.id == id }?.color, size = 10.dp)
                Text(
                    "  ${subjects.firstOrNull { it.id == id }?.name ?: none} · ${formatDuration(m)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
