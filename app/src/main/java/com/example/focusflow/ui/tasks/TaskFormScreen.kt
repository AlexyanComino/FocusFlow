package com.example.focusflow.ui.tasks

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.example.focusflow.domain.model.Priority
import com.example.focusflow.domain.model.TaskInput
import com.example.focusflow.domain.model.TaskType
import com.example.focusflow.ui.components.DropdownField
import com.example.focusflow.ui.components.DueDatePickerDialog
import com.example.focusflow.ui.components.TimePickerDialog
import com.example.focusflow.ui.components.UiStateContent
import com.example.focusflow.ui.components.endOfDay
import com.example.focusflow.ui.components.formatDate
import com.example.focusflow.ui.components.formatTime
import com.example.focusflow.ui.components.toLocalTime
import com.example.focusflow.ui.components.withDate
import com.example.focusflow.ui.components.withTime
import java.time.Instant

private val EstimatePresets = listOf(15, 30, 60, 90, 120, 180)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskFormScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TaskFormViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { viewModel.messages.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.task_form_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.profile_action_back),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        UiStateContent(state, onRetry = viewModel::load, modifier = Modifier.padding(padding)) { content ->
            val task = content.task
            var title by rememberSaveable { mutableStateOf(task?.title.orEmpty()) }
            // No error on a form nobody has typed in yet.
            var titleEdited by rememberSaveable { mutableStateOf(false) }
            var notes by rememberSaveable { mutableStateOf(task?.notes.orEmpty()) }
            var type by rememberSaveable { mutableStateOf(task?.type ?: TaskType.ASSIGNMENT) }
            var priority by rememberSaveable { mutableStateOf(task?.priority ?: Priority.MEDIUM) }
            var subjectId by rememberSaveable { mutableStateOf(task?.subjectId) }
            var projectId by rememberSaveable { mutableStateOf(task?.projectId) }
            var dueAt by rememberSaveable { mutableStateOf<Instant?>(task?.dueAt) }
            var estimate by rememberSaveable { mutableStateOf((task?.estimatedMinutes ?: 60).toString()) }
            var pickingDate by rememberSaveable { mutableStateOf(false) }
            var pickingTime by rememberSaveable { mutableStateOf(false) }
            val estimateMinutes = estimate.toIntOrNull() ?: 0
            // Hides the hint once applied, so that a second tap cannot correct the corrected value.
            var applied by rememberSaveable { mutableStateOf<String?>(null) }
            val none = stringResource(R.string.subject_none)
            val noProject = stringResource(R.string.project_none)

            Column(
                // Readable line length on tablets and landscape.
                Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 200) { title = it; titleEdited = true } },
                    label = { Text(stringResource(R.string.task_label_title)) },
                    isError = titleEdited && title.isBlank(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.task_label_notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                DropdownField(
                    label = stringResource(R.string.task_label_type),
                    selectedLabel = stringResource(type.labelRes),
                    options = TaskType.entries.map { stringResource(it.labelRes) to it },
                    onSelect = { type = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                DropdownField(
                    label = stringResource(R.string.task_label_priority),
                    selectedLabel = stringResource(priority.labelRes),
                    options = Priority.entries.map { stringResource(it.labelRes) to it },
                    onSelect = { priority = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                DropdownField(
                    label = stringResource(R.string.subjects_title),
                    selectedLabel = content.subjects.firstOrNull { it.id == subjectId }?.name ?: none,
                    options = listOf(none to null) + content.subjects.map { it.name to it.id },
                    onSelect = { subjectId = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                DropdownField(
                    label = stringResource(R.string.projects_title),
                    selectedLabel = content.projects.firstOrNull { it.id == projectId }?.name ?: noProject,
                    options = listOf(noProject to null) + content.projects.map { it.name to it.id },
                    onSelect = { projectId = it },
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { pickingDate = true }) {
                        Text(dueAt?.let { formatDate(it) } ?: stringResource(R.string.due_date_none))
                    }
                    dueAt?.let {
                        OutlinedButton(onClick = { pickingTime = true }) { Text(formatTime(it)) }
                        TextButton(onClick = { dueAt = null }) { Text(stringResource(R.string.action_clear)) }
                    }
                }

                OutlinedTextField(
                    value = estimate,
                    onValueChange = { v -> if (v.length <= 5 && v.all(Char::isDigit)) estimate = v },
                    label = { Text(stringResource(R.string.task_label_estimate)) },
                    isError = estimateMinutes <= 0,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                val subject = content.subjects.firstOrNull { it.id == subjectId }
                val accuracy = content.accuracy[subjectId]
                val corrected = accuracy?.correct(estimateMinutes)
                if (subject != null && corrected != null && applied != "$subjectId:$estimate") {
                    Column {
                        Text(
                            stringResource(R.string.estimate_hint, accuracy.factor, subject.name),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        TextButton(onClick = { estimate = corrected.toString(); applied = "$subjectId:$corrected" }) {
                            Text(stringResource(R.string.estimate_apply, formatDuration(corrected)))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EstimatePresets.take(4).forEach { m ->
                        FilterChip(
                            selected = estimateMinutes == m,
                            onClick = { estimate = m.toString() },
                            label = { Text(formatDuration(m)) },
                        )
                    }
                }

                val context = LocalContext.current
                val save = {
                    viewModel.save(
                        TaskInput(title, notes, type, subjectId, projectId, dueAt, priority, estimateMinutes),
                        onNavigateBack,
                    )
                }
                // A deadline means reminders, which Android 13+ only shows with a permission. Saves either way.
                val askThenSave = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { save() }
                Button(
                    onClick = {
                        val ask = Build.VERSION.SDK_INT >= 33 && dueAt != null && viewModel.remindersEnabled &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        if (ask) askThenSave.launch(Manifest.permission.POST_NOTIFICATIONS) else save()
                    },
                    enabled = title.isNotBlank() && estimateMinutes > 0,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.profile_action_save)) }
            }

            if (pickingDate) {
                DueDatePickerDialog(
                    initial = dueAt,
                    onDismiss = { pickingDate = false },
                    onPick = { date ->
                        dueAt = dueAt?.withDate(date) ?: date.endOfDay()
                        pickingDate = false
                    },
                )
            }
            if (pickingTime) {
                TimePickerDialog(
                    initial = dueAt!!.toLocalTime(),
                    onDismiss = { pickingTime = false },
                    onPick = { time ->
                        dueAt = dueAt!!.withTime(time)
                        pickingTime = false
                    },
                )
            }
        }
    }
}
