package com.example.focusflow.ui.calendar

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.focusflow.R
import com.example.focusflow.domain.CalendarItem
import com.example.focusflow.domain.CalendarItemKind
import com.example.focusflow.ui.components.UiStateContent
import com.example.focusflow.ui.subjects.parseColor
import com.example.focusflow.ui.theme.glass
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle

private val HourHeight = 56.dp
private val TimeColumnWidth = 40.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onOpenTask: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_calendar)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                actions = {
                    IconButton(onClick = viewModel::previousWeek) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.calendar_previous_week))
                    }
                    TextButton(onClick = viewModel::today) { Text(stringResource(R.string.calendar_today)) }
                    IconButton(onClick = viewModel::nextWeek) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.calendar_next_week))
                    }
                },
            )
        },
    ) { padding ->
        UiStateContent(state, onRetry = viewModel::load, modifier = Modifier.padding(padding)) { content ->
            WeekGrid(content, onOpenTask)
        }
    }
}

@Composable
private fun WeekGrid(content: CalendarContent, onOpenTask: (String) -> Unit) {
    val days = remember(content.weekStart) { List(7) { content.weekStart.plusDays(it.toLong()) } }
    val gridLine = MaterialTheme.colorScheme.outlineVariant
    // Open on the working day (or the first item if it is earlier), not on the night hours.
    val firstMinute = minOf(8 * 60, content.items.minOfOrNull { it.startMinute } ?: (8 * 60))
    val firstPixel = with(LocalDensity.current) { (HourHeight * (firstMinute / 60f)).roundToPx() }
    Column {
        Text(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(days.first()) + " – " +
                DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(days.last()),
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelLarge,
        )
        if (content.items.isEmpty()) {
            Text(
                stringResource(R.string.calendar_empty),
                Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(Modifier.fillMaxWidth()) {
            Box(Modifier.width(TimeColumnWidth))
            days.forEach { day ->
                val isToday = day == content.today
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(day.dayOfWeek.getDisplayName(TextStyle.SHORT, LocalConfiguration.current.locales[0]), fontSize = 11.sp)
                    Text(
                        day.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isToday) MaterialTheme.colorScheme.primary else Color.Unspecified,
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().verticalScroll(rememberScrollState(firstPixel))) {
            Column(Modifier.width(TimeColumnWidth)) {
                repeat(24) { h ->
                    Box(Modifier.height(HourHeight)) {
                        Text("%02d:00".format(h), fontSize = 10.sp, modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
            days.forEach { day ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(HourHeight * 24)
                        .drawBehind {
                            repeat(24) { h ->
                                drawLine(gridLine, Offset(0f, h * HourHeight.toPx()), Offset(size.width, h * HourHeight.toPx()))
                            }
                            drawLine(gridLine, Offset(0f, 0f), Offset(0f, size.height))
                        },
                ) {
                    content.items.filter { it.date == day }.forEach { item ->
                        CalendarBlock(item, content, onOpenTask)
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarBlock(item: CalendarItem, content: CalendarContent, onOpenTask: (String) -> Unit) {
    val color = content.subjects.firstOrNull { it.id == item.subjectId }?.color?.let(::parseColor)
        ?: MaterialTheme.colorScheme.primary
    val isDeadline = item.kind == CalendarItemKind.DEADLINE
    val height = (HourHeight * (item.durationMinutes / 60f)).coerceAtLeast(20.dp)
    Box(
        Modifier
            .offset(y = HourHeight * (item.startMinute / 60f))
            .padding(horizontal = 1.dp)
            .fillMaxWidth()
            .height(height)
            .background(color, RoundedCornerShape(4.dp))
            .clickable { onOpenTask(item.taskId) },
    ) {
        Text(
            (if (isDeadline) "⏰ " else "") + item.title,
            fontSize = 9.sp,
            color = if (color.luminance() > 0.5f) Color.Black else Color.White,
            lineHeight = 11.sp,
            // As many lines as the block has room for.
            maxLines = (height / 13.dp).toInt().coerceAtLeast(1),
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(2.dp),
        )
    }
}
