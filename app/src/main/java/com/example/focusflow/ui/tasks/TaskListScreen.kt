package com.example.focusflow.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.focusflow.R
import com.example.focusflow.domain.PriorityScore
import com.example.focusflow.domain.TaskFilter
import com.example.focusflow.domain.TaskSuggestion
import com.example.focusflow.domain.TaskSort
import com.example.focusflow.domain.isOverdue
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.TaskType
import com.example.focusflow.ui.components.EmptyState
import com.example.focusflow.ui.components.PriorityChip
import com.example.focusflow.ui.components.SubjectDot
import com.example.focusflow.ui.components.UiStateContent
import com.example.focusflow.ui.components.formatDate
import com.example.focusflow.ui.components.formatTime
import com.example.focusflow.ui.components.toLocalDate
import com.example.focusflow.ui.subjects.parseColor
import java.time.Instant
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    onOpenTask: (String) -> Unit,
    onNewTask: () -> Unit,
    onOpenSubjects: () -> Unit,
    onOpenProjects: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TaskListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { viewModel.messages.collect { snackbar.showSnackbar(it) } }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            viewModel.refreshScores()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_today)) },
                actions = {
                    TextButton(onClick = onOpenSubjects) { Text(stringResource(R.string.subjects_title)) }
                    TextButton(onClick = onOpenProjects) { Text(stringResource(R.string.projects_title)) }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNewTask) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.task_add))
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        UiStateContent(state, onRetry = viewModel::load, modifier = Modifier.padding(padding)) { content ->
            val now = remember(content) { Instant.now() }
            Column {
                FilterBar(content, viewModel::setFilter, viewModel::setSort)
                val visible = content.visibleTasks
                if (content.tasks.isEmpty()) {
                    FirstRunGuide(hasSubject = content.subjects.isNotEmpty(), onOpenSubjects, onNewTask)
                } else if (visible.isEmpty()) {
                    EmptyState(stringResource(R.string.tasks_no_match))
                } else {
                    LazyColumn {
                        items(content.suggestions, key = { "s" + it.task.id }) { suggestion ->
                            SuggestionCard(suggestion, onAccept = { viewModel.acceptSuggestion(suggestion) }, onDismiss = { viewModel.dismissSuggestion(suggestion.task.id) })
                        }
                        items(visible, key = { it.id }) { task ->
                            TaskRow(
                                modifier = Modifier.animateItem(),
                                task = task,
                                subjectColor = content.subjects.firstOrNull { it.id == task.subjectId }?.color,
                                overdue = task.isOverdue(now),
                                score = content.scores[task.id].takeIf { content.sort == TaskSort.SMART },
                                onToggle = { viewModel.setDone(task, it) },
                                onClick = { onOpenTask(task.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Empty-list guidance: first create a subject, then the first task. */
@Composable
private fun FirstRunGuide(hasSubject: Boolean, onOpenSubjects: () -> Unit, onNewTask: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(if (hasSubject) R.string.guide_step_task else R.string.guide_step_subject),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Button(onClick = if (hasSubject) onNewTask else onOpenSubjects) {
            Text(stringResource(if (hasSubject) R.string.task_add else R.string.subjects_add))
        }
        if (!hasSubject) {
            TextButton(onClick = onNewTask) { Text(stringResource(R.string.guide_skip_subject)) }
        }
    }
}

@Composable
private fun SuggestionCard(suggestion: TaskSuggestion, onAccept: () -> Unit, onDismiss: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(stringResource(R.string.suggestion_title, suggestion.task.title), style = MaterialTheme.typography.titleSmall)
            suggestion.blocks.forEach {
                Text("${formatDate(it.start)} ${formatTime(it.start)} · ${formatDuration(it.minutes)}", style = MaterialTheme.typography.bodyMedium)
            }
            if (suggestion.afterDeadline) {
                Text(stringResource(R.string.suggestion_overdue), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            if (suggestion.unplacedMinutes > 0) {
                Text(
                    stringResource(R.string.suggestion_unplaced, formatDuration(suggestion.unplacedMinutes)),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Row(Modifier.align(Alignment.End)) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.suggestion_dismiss)) }
                Button(onClick = onAccept) { Text(stringResource(R.string.suggestion_accept)) }
            }
        }
    }
}

@Composable
private fun FilterBar(
    content: TaskListContent,
    onFilter: (TaskFilter) -> Unit,
    onSort: (TaskSort) -> Unit,
) {
    val f = content.filter
    val all = stringResource(R.string.filter_all)
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MenuChip(
            label = stringResource(R.string.filter_status),
            selected = f.status?.let { stringResource(it.labelRes) },
            options = listOf(all to null) + TaskStatus.entries.map { stringResource(it.labelRes) to it },
        ) { onFilter(f.copy(status = it)) }
        MenuChip(
            label = stringResource(R.string.subjects_title),
            selected = content.subjects.firstOrNull { it.id == f.subjectId }?.name,
            options = listOf(all to null) + content.subjects.map { it.name to it.id },
        ) { onFilter(f.copy(subjectId = it)) }
        MenuChip(
            label = stringResource(R.string.projects_title),
            selected = content.projects.firstOrNull { it.id == f.projectId }?.name,
            options = listOf(all to null) + content.projects.map { it.name to it.id },
        ) { onFilter(f.copy(projectId = it)) }
        MenuChip(
            label = stringResource(R.string.task_label_type),
            selected = f.type?.let { stringResource(it.labelRes) },
            options = listOf(all to null) + TaskType.entries.map { stringResource(it.labelRes) to it },
        ) { onFilter(f.copy(type = it)) }
        MenuChip(
            label = stringResource(R.string.sort_label),
            selected = stringResource(content.sort.labelRes),
            options = listOf(
                stringResource(R.string.sort_smart) to TaskSort.SMART,
                stringResource(R.string.sort_due) to TaskSort.DUE_DATE,
                stringResource(R.string.sort_priority) to TaskSort.PRIORITY,
            ),
        ) { onSort(it ?: TaskSort.SMART) }
    }
}

/** [selected] is the label of the active option, or null when nothing restricts the list. */
@Composable
private fun <T> MenuChip(
    label: String,
    selected: String?,
    options: List<Pair<String, T?>>,
    onSelect: (T?) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = selected != null,
            onClick = { open = true },
            label = { Text(selected?.let { "$label: $it" } ?: label) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (text, value) ->
                DropdownMenuItem(text = { Text(text) }, onClick = { onSelect(value); open = false })
            }
        }
    }
}

private const val URGENT_SCORE = 0.7

@Composable
fun TaskRow(
    task: Task,
    modifier: Modifier = Modifier,
    subjectColor: String?,
    overdue: Boolean,
    score: PriorityScore?,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    val done = task.status == TaskStatus.DONE
    ListItem(
        modifier = modifier.clickable(onClick = onClick),
        leadingContent = {
            SubjectDot(subjectColor)
        },
        headlineContent = {
            Text(task.title, textDecoration = if (done) TextDecoration.LineThrough else null)
        },
        supportingContent = {
            val parts = listOfNotNull(task.dueAt?.let { formatDate(it) }, formatDuration(task.estimatedMinutes))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PriorityChip(task.priority)
                    Text(parts.joinToString(" · "), color = if (overdue) MaterialTheme.colorScheme.error else Color.Unspecified)
                }
                if (overdue) {
                    Text(stringResource(R.string.task_overdue), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                } else if (score != null && !done) {
                    val badge = when {
                        task.dueAt?.toLocalDate() == LocalDate.now() -> R.string.task_due_today
                        score.score >= URGENT_SCORE -> R.string.task_urgent
                        else -> null
                    }
                    badge?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelMedium) }
                }
                if (score != null) {
                    Text(
                        stringResource(
                            R.string.task_score_breakdown,
                            (score.urgency * 100).roundToInt(),
                            (score.importance * 100).roundToInt(),
                            (score.pressure * 100).roundToInt(),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        trailingContent = {
            val label = stringResource(if (done) R.string.task_mark_todo else R.string.task_mark_done, task.title)
            Checkbox(checked = done, onCheckedChange = onToggle, modifier = Modifier.semantics { contentDescription = label })
        },
        colors = if (overdue) {
            ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f))
        } else {
            ListItemDefaults.colors()
        },
    )
}
