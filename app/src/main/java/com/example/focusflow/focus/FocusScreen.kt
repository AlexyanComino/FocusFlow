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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val remaining = timer.remaining(now)
            val seconds = (remaining + 999) / 1000
            Text(
                stringResource(
                    when (timer.phase) {
                        FocusPhase.WORK -> R.string.focus_phase_work
                        FocusPhase.SHORT_BREAK -> R.string.focus_phase_break
                        FocusPhase.LONG_BREAK -> R.string.focus_phase_long_break
                    },
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val c = timer.config
            val totalMs = 60_000L * when (timer.phase) {
                FocusPhase.WORK -> c.workMinutes
                FocusPhase.SHORT_BREAK -> c.breakMinutes
                FocusPhase.LONG_BREAK -> c.longBreakMinutes
            }
            val track = MaterialTheme.colorScheme.outlineVariant
            val ink = MaterialTheme.colorScheme.primary
            Box(Modifier.padding(vertical = 16.dp).size(288.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    val inset = stroke.width / 2
                    val arc = Size(size.width - stroke.width, size.height - stroke.width)
                    drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = stroke)
                    drawArc(ink, -90f, 360f * (remaining.toFloat() / totalMs).coerceIn(0f, 1f), false, Offset(inset, inset), arc, style = stroke)
                }
                Text("%02d:%02d".format(seconds / 60, seconds % 60), style = MaterialTheme.typography.displayLarge)
            }
            Text(
                stringResource(R.string.focus_cycles, timer.completedWork),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            DropdownField(
                label = stringResource(R.string.focus_task),
                selectedLabel = selected?.title ?: stringResource(R.string.focus_pick_task),
                options = tasks.map { it.title to it },
                onSelect = viewModel::selectTask,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    !timer.active -> Button(onClick = ::startWithPermission, enabled = selected != null, shape = RoundedCornerShape(12.dp)) {
                        Text(stringResource(R.string.focus_start))
                    }
                    timer.running -> OutlinedButton(onClick = viewModel::pause, shape = RoundedCornerShape(12.dp)) { Text(stringResource(R.string.focus_pause)) }
                    else -> Button(onClick = viewModel::resume, shape = RoundedCornerShape(12.dp)) { Text(stringResource(R.string.focus_resume)) }
                }
                if (timer.active) {
                    OutlinedButton(onClick = viewModel::stop, shape = RoundedCornerShape(12.dp)) { Text(stringResource(R.string.focus_stop)) }
                    if (timer.phase != FocusPhase.WORK) {
                        OutlinedButton(onClick = viewModel::skipBreak, shape = RoundedCornerShape(12.dp)) { Text(stringResource(R.string.focus_skip_break)) }
                    }
                }
            }

            if (!timer.active) ConfigFields(timer.config, viewModel::configure)
        }
    }
}

@Composable
private fun ConfigFields(config: FocusConfig, onChange: (FocusConfig) -> Unit) {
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
    Text(stringResource(R.string.focus_settings), style = MaterialTheme.typography.titleMedium)
    field(R.string.focus_work_minutes, config.workMinutes, 180) { config.copy(workMinutes = it) }
    field(R.string.focus_break_minutes, config.breakMinutes, 60) { config.copy(breakMinutes = it) }
    field(R.string.focus_long_break_minutes, config.longBreakMinutes, 120) { config.copy(longBreakMinutes = it) }
    field(R.string.focus_cycles_before_long, config.cyclesBeforeLongBreak, 12) { config.copy(cyclesBeforeLongBreak = it) }
}
