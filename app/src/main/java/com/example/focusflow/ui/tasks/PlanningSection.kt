package com.example.focusflow.ui.tasks

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.focusflow.R
import com.example.focusflow.domain.DEFAULT_BLOCK_MINUTES
import com.example.focusflow.domain.PlannedBlock
import com.example.focusflow.domain.endsAfterDeadline
import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.WorkSession
import com.example.focusflow.domain.remainingUnplannedMinutes
import com.example.focusflow.domain.splitEstimate
import com.example.focusflow.ui.components.DueDatePickerDialog
import com.example.focusflow.ui.components.TimePickerDialog
import com.example.focusflow.ui.components.formatDate
import com.example.focusflow.ui.components.formatTime
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@Composable
fun PlanningSection(
    task: Task,
    sessions: List<WorkSession>,
    onPlan: (List<PlannedBlock>) -> Unit,
    onMove: (String, PlannedBlock) -> Unit,
    onDelete: (String) -> Unit,
) {
    val remaining = remainingUnplannedMinutes(task, sessions)
    // null = closed; a blank-id session = new
    var editing by rememberSaveable { mutableStateOf<WorkSession?>(null) }
    val planned = sessions.filter { it.status == SessionStatus.PLANNED }

    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Text(stringResource(R.string.planning_title), style = MaterialTheme.typography.titleMedium)
    Text(
        stringResource(R.string.planning_remaining, formatDuration(remaining)),
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(vertical = 4.dp),
    )
    planned.forEach { s ->
        val start = s.plannedStart ?: return@forEach
        val warn = task.endsAfterDeadline(PlannedBlock(start, s.plannedMinutes ?: 0))
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = { Text("${formatDate(start)} ${formatTime(start)} · ${formatDuration(s.plannedMinutes ?: 0)}") },
            supportingContent = if (warn) {
                { Text(stringResource(R.string.planning_after_deadline), color = MaterialTheme.colorScheme.error) }
            } else null,
            trailingContent = {
                Row {
                    IconButton(onClick = { editing = s }) {
                        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.action_edit))
                    }
                    IconButton(onClick = { onDelete(s.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete))
                    }
                }
            },
        )
    }
    Button(onClick = { editing = NEW_SESSION }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(stringResource(R.string.planning_add))
    }

    editing?.let { session ->
        SessionDialog(
            task = task,
            session = session,
            remaining = remaining,
            onDismiss = { editing = null },
            onSave = { blocks ->
                if (session.id.isEmpty()) onPlan(blocks) else onMove(session.id, blocks.first())
                editing = null
            },
        )
    }
}

private val NEW_SESSION = WorkSession("", "", SessionStatus.PLANNED, null, null, null, null)

@Composable
private fun SessionDialog(
    task: Task,
    session: WorkSession,
    remaining: Int,
    onDismiss: () -> Unit,
    onSave: (List<PlannedBlock>) -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val isNew = session.id.isEmpty()
    val initial = session.plannedStart?.atZone(zone)
    var date by rememberSaveable { mutableStateOf(initial?.toLocalDate() ?: LocalDate.now().plusDays(1)) }
    var time by rememberSaveable { mutableStateOf(initial?.toLocalTime()?.withSecond(0)?.withNano(0) ?: LocalTime.of(18, 0)) }
    var minutes by rememberSaveable {
        mutableStateOf((session.plannedMinutes ?: remaining.coerceIn(1, DEFAULT_BLOCK_MINUTES)).toString())
    }
    var split by rememberSaveable { mutableStateOf(false) }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    var pickingTime by rememberSaveable { mutableStateOf(false) }

    val length = minutes.toIntOrNull() ?: 0
    // Split mode: the remaining time is cut into blocks of at most `length`, one per consecutive day.
    val blocks = if (split) {
        splitEstimate(remaining, length).mapIndexed { i, m ->
            PlannedBlock(date.plusDays(i.toLong()).atTime(time).atZone(zone).toInstant(), m)
        }
    } else {
        listOf(PlannedBlock(date.atTime(time).atZone(zone).toInstant(), length))
    }
    val afterDeadline = blocks.any { task.endsAfterDeadline(it) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (isNew) R.string.planning_add else R.string.planning_move)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { pickingDate = true }) {
                        Text(formatDate(date.atStartOfDay(zone).toInstant()))
                    }
                    OutlinedButton(onClick = { pickingTime = true }) {
                        Text(formatTime(date.atTime(time).atZone(zone).toInstant()))
                    }
                }
                OutlinedTextField(
                    value = minutes,
                    onValueChange = { v -> if (v.length <= 4 && v.all(Char::isDigit)) minutes = v },
                    label = {
                        Text(stringResource(if (split) R.string.planning_max_block else R.string.planning_duration))
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                if (isNew) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = split, onCheckedChange = { split = it })
                        Text(stringResource(R.string.planning_split), Modifier.padding(start = 8.dp))
                    }
                    if (split) {
                        Text(
                            pluralStringResource(R.plurals.planning_split_preview, blocks.size, blocks.size, formatDuration(remaining)),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                if (afterDeadline) {
                    Text(stringResource(R.string.planning_after_deadline), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(blocks) }, enabled = blocks.isNotEmpty() && length > 0) {
                Text(stringResource(R.string.profile_action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.profile_action_cancel)) }
        },
    )

    if (pickingDate) {
        DueDatePickerDialog(
            initial = date.atStartOfDay(zone).toInstant(),
            onDismiss = { pickingDate = false },
            onPick = { date = it; pickingDate = false },
        )
    }
    if (pickingTime) {
        TimePickerDialog(initial = time, onDismiss = { pickingTime = false }, onPick = { time = it; pickingTime = false })
    }
}
