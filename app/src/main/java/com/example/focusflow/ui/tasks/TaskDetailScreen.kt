package com.example.focusflow.ui.tasks

import androidx.compose.runtime.saveable.rememberSaveable
import com.example.focusflow.domain.model.TaskStatus
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.focusflow.R
import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.ui.components.GlassFilterChip
import com.example.focusflow.ui.components.UiStateContent
import com.example.focusflow.ui.components.formatDate
import com.example.focusflow.ui.components.formatTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
    onNavigateBack: () -> Unit,
    onEdit: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TaskDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.messages.collect { snackbar.showSnackbar(it) } }
    // Reload after returning from the edit form.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.task_detail_title)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.profile_action_back),
                        )
                    }
                },
                actions = {
                    (state as? com.example.focusflow.core.UiState.Success)?.data?.let {
                        IconButton(onClick = { onEdit(it.task.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.action_edit))
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete))
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        UiStateContent(state, onRetry = viewModel::load, modifier = Modifier.padding(padding)) { detail ->
            val task = detail.task
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
                Text(task.title, style = MaterialTheme.typography.headlineSmall)
                if (task.notes.isNotBlank()) {
                    Text(task.notes, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyLarge)
                }
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskStatus.entries.forEach { status ->
                        GlassFilterChip(
                            selected = task.status == status,
                            onClick = { viewModel.setStatus(status) },
                            label = stringResource(status.labelRes),
                        )
                    }
                }
                val none = stringResource(R.string.none)
                DetailRow(R.string.task_label_type, stringResource(task.type.labelRes))
                DetailRow(R.string.task_label_priority, stringResource(task.priority.labelRes))
                DetailRow(R.string.subjects_title, detail.subject?.name ?: none)
                DetailRow(R.string.projects_title, detail.project?.name ?: none)
                DetailRow(
                    R.string.task_label_due,
                    task.dueAt?.let { "${formatDate(it)} ${formatTime(it)}" } ?: stringResource(R.string.due_date_none),
                )
                DetailRow(R.string.task_label_estimate_short, formatDuration(task.estimatedMinutes))
                DetailRow(
                    R.string.task_time_worked,
                    formatDuration(
                        detail.sessions.filter { it.status == SessionStatus.COMPLETED }.sumOf { it.actualMinutes ?: 0 },
                    ),
                )
                PlanningSection(
                    task = task,
                    sessions = detail.sessions,
                    onPlan = viewModel::plan,
                    onMove = viewModel::move,
                    onDelete = viewModel::deleteSession,
                )
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.task_delete_title)) },
            text = { Text(stringResource(R.string.task_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete(onNavigateBack)
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.profile_action_cancel))
                }
            },
        )
    }
}

@Composable
private fun DetailRow(labelRes: Int, value: String) {
    ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        overlineContent = { Text(stringResource(labelRes)) },
        headlineContent = { Text(value) },
    )
}
