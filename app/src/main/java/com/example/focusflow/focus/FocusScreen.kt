package com.example.focusflow.focus

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.focusflow.R
import com.example.focusflow.domain.FocusConfig
import com.example.focusflow.domain.FocusPhase
import com.example.focusflow.ui.components.DropdownField
import com.example.focusflow.ui.components.UiStateContent
import com.example.focusflow.ui.theme.Spacing

@Composable
fun FocusScreen(
    modifier: Modifier = Modifier,
    viewModel: FocusViewModel = hiltViewModel(),
) {
    val timer by viewModel.timer.collectAsStateWithLifecycle()
    val now by viewModel.clock.collectAsStateWithLifecycle()
    val tasksState by viewModel.openTasks.collectAsStateWithLifecycle()
    val selected by viewModel.selectedTask.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // The tab keeps its ViewModel, so tasks added elsewhere only show up if reloaded.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }

    // Android 13+: the ongoing notification needs this permission. The timer works without it.
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { viewModel.start() }
    fun startWithPermission() {
        val needs = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needs) permission.launch(Manifest.permission.POST_NOTIFICATIONS) else viewModel.start()
    }

    UiStateContent(tasksState, onRetry = viewModel::load, modifier = modifier) { tasks ->
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenH, vertical = Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.section),
        ) {
            val remaining = timer.remaining(now)
            val totalMs = 60_000L * when (timer.phase) {
                FocusPhase.WORK -> timer.config.workMinutes
                FocusPhase.SHORT_BREAK -> timer.config.breakMinutes
                FocusPhase.LONG_BREAK -> timer.config.longBreakMinutes
            }

            PhasePill(timer.phase)
            TimerRing(remaining, totalMs)
            CycleProgress(timer.completedWork, timer.config.cyclesBeforeLongBreak)

            DropdownField(
                label = stringResource(R.string.focus_task),
                selectedLabel = selected?.title ?: stringResource(R.string.focus_pick_task),
                options = tasks.map { it.title to it },
                onSelect = viewModel::selectTask,
                modifier = Modifier.fillMaxWidth(),
            )

            Controls(
                timerActive = timer.active,
                timerRunning = timer.running,
                isBreak = timer.phase != FocusPhase.WORK,
                canStart = selected != null,
                onStart = ::startWithPermission,
                onPause = viewModel::pause,
                onResume = viewModel::resume,
                onStop = viewModel::stop,
                onSkipBreak = viewModel::skipBreak,
            )

            if (!timer.active) {
                ConfigFields(timer.config, viewModel::configure)
            }
        }
    }
}

@Composable
private fun PhasePill(phase: FocusPhase) {
    val label = stringResource(
        when (phase) {
            FocusPhase.WORK -> R.string.focus_phase_work
            FocusPhase.SHORT_BREAK -> R.string.focus_phase_break
            FocusPhase.LONG_BREAK -> R.string.focus_phase_long_break
        },
    )
    Box(
        Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = Spacing.md, vertical = Spacing.xs),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun TimerRing(remaining: Long, totalMs: Long) {
    val seconds = ((remaining + 999) / 1000)
    val progress = (remaining.toFloat() / totalMs).coerceIn(0f, 1f)
    val track = MaterialTheme.colorScheme.outlineVariant
    val colors = MaterialTheme.colorScheme

    Box(Modifier.size(288.dp).padding(Spacing.md), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2
            val arc = Size(size.width - stroke.width, size.height - stroke.width)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = stroke)
            if (progress > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(colors.primary, colors.secondary), center = center),
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arc,
                    style = stroke,
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "%02d:%02d".format(seconds / 60, seconds % 60),
                style = MaterialTheme.typography.displayLarge,
                color = colors.onSurface,
            )
            Text(
                stringResource(R.string.focus_of_minutes, totalMs / 60_000),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CycleProgress(completedWork: Int, cycleLength: Int) {
    val length = cycleLength.coerceAtLeast(1)
    val position = completedWork % length
    val colors = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            repeat(length) { i ->
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (i < position) colors.primary else colors.outlineVariant),
                )
            }
        }
        Text(
            stringResource(R.string.focus_cycles, completedWork),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun Controls(
    timerActive: Boolean,
    timerRunning: Boolean,
    isBreak: Boolean,
    canStart: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onSkipBreak: () -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        if (!timerActive) {
            Button(onClick = onStart, enabled = canStart, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.focus_start))
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Button(
                    onClick = if (timerRunning) onPause else onResume,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(if (timerRunning) R.string.focus_pause else R.string.focus_resume))
                }
                OutlinedButton(onClick = onStop) {
                    Text(stringResource(R.string.focus_stop))
                }
            }
            if (isBreak) {
                OutlinedButton(onClick = onSkipBreak, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.focus_skip_break))
                }
            }
        }
    }
}

@Composable
private fun ConfigFields(config: FocusConfig, onChange: (FocusConfig) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Text(stringResource(R.string.focus_settings), style = MaterialTheme.typography.titleMedium)

            @Composable
            fun field(label: Int, value: Int, max: Int, update: (Int) -> FocusConfig) {
                // The typed text is kept apart so the field can be emptied before typing a new number.
                var text by rememberSaveable(value) { mutableStateOf(value.toString()) }
                OutlinedTextField(
                    value = text,
                    onValueChange = { v ->
                        val n = v.toIntOrNull()
                        if (v.isEmpty()) {
                            text = v
                        } else if (v.all(Char::isDigit) && n != null && n in 1..max) {
                            text = v
                            onChange(update(n))
                        }
                    },
                    isError = text.isEmpty(),
                    label = { Text(stringResource(label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            field(R.string.focus_work_minutes, config.workMinutes, 180) { config.copy(workMinutes = it) }
            field(R.string.focus_break_minutes, config.breakMinutes, 60) { config.copy(breakMinutes = it) }
            field(R.string.focus_long_break_minutes, config.longBreakMinutes, 120) { config.copy(longBreakMinutes = it) }
            field(R.string.focus_cycles_before_long, config.cyclesBeforeLongBreak, 12) { config.copy(cyclesBeforeLongBreak = it) }
        }
    }
}