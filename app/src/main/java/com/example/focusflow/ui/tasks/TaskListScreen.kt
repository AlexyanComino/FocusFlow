package com.example.focusflow.ui.tasks

import androidx.compose.ui.res.pluralStringResource
import java.time.temporal.ChronoUnit
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChipDefaults
import com.example.focusflow.domain.model.Priority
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
import com.example.focusflow.ui.components.SubjectDot
import com.example.focusflow.ui.components.UiStateContent
import com.example.focusflow.ui.components.formatDate
import com.example.focusflow.ui.components.formatTime
import com.example.focusflow.ui.components.toLocalDate
import com.example.focusflow.ui.subjects.parseColor
import com.example.focusflow.ui.theme.glass
import java.time.Instant
import java.time.LocalDate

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
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_today)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                actions = {
                    TextButton(onClick = onOpenSubjects) { Text(stringResource(R.string.subjects_title)) }
                    TextButton(onClick = onOpenProjects) { Text(stringResource(R.string.projects_title)) }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNewTask,
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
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
                        // One at a time, so the tasks stay on screen; dismissing or accepting reveals the next.
                        items(content.suggestions.take(1), key = { "s" + it.task.id }) { suggestion ->
                            SuggestionCard(suggestion, onAccept = { viewModel.acceptSuggestion(suggestion) }, onDismiss = { viewModel.dismissSuggestion(suggestion.task.id) })
                        }
                        items(visible, key = { it.id }) { task ->
                            val overdue = task.isOverdue(now)
                            val first = content.sort == TaskSort.SMART && task.id == visible.first().id
                            TaskRow(
                                reason = if (first && task.status != TaskStatus.DONE) rankReason(task, overdue) else null,
                                modifier = Modifier.animateItem(),
                                task = task,
                                subjectColor = content.subjects.firstOrNull { it.id == task.subjectId }?.color,
                                overdue = overdue,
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
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).glass(RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.suggestion_title, suggestion.task.title), style = MaterialTheme.typography.titleSmall)
            suggestion.blocks.forEach {
                Text("${formatDate(it.start)} ${formatTime(it.start)} · ${formatDuration(it.minutes)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            Row(Modifier.align(Alignment.End).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.suggestion_dismiss)) }
                Button(onClick = onAccept, shape = RoundedCornerShape(10.dp)) { Text(stringResource(R.string.suggestion_accept)) }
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
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MenuChip(
            label = stringResource(R.string.sort_label),
            selected = stringResource(content.sort.labelRes),
            options = listOf(
                stringResource(R.string.sort_smart) to TaskSort.SMART,
                stringResource(R.string.sort_due) to TaskSort.DUE_DATE,
                stringResource(R.string.sort_priority) to TaskSort.PRIORITY,
            ),
        ) { onSort(it ?: TaskSort.SMART) }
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
            shape = RoundedCornerShape(10.dp),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true, selected = selected != null,
                borderColor = MaterialTheme.colorScheme.outlineVariant,
                selectedBorderColor = MaterialTheme.colorScheme.primary,
            ),
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (text, value) ->
                DropdownMenuItem(text = { Text(text) }, onClick = { onSelect(value); open = false })
            }
        }
    }
}

private const val URGENT_SCORE = 0.7

/** Why the smart sort put this task first: its deadline, size and priority. */
@Composable
private fun rankReason(task: Task, overdue: Boolean): String {
    val days = task.dueAt?.let { ChronoUnit.DAYS.between(LocalDate.now(), it.toLocalDate()).toInt() }
    val deadline = when {
        days == null -> stringResource(R.string.reason_no_deadline)
        overdue -> stringResource(R.string.reason_overdue)
        days == 0 -> stringResource(R.string.reason_today)
        days == 1 -> stringResource(R.string.reason_tomorrow)
        else -> pluralStringResource(R.plurals.reason_days, days, days)
    }
    return stringResource(
        R.string.reason_first, deadline, formatDuration(task.estimatedMinutes), stringResource(task.priority.labelRes).lowercase(),
    )
}

/** The rule on the row's left edge: taller and bolder as the task gets more pressing. */
@Composable
fun TaskRow(
    task: Task,
    modifier: Modifier = Modifier,
    subjectColor: String?,
    overdue: Boolean,
    score: PriorityScore?,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    reason: String? = null,
) {
    val done = task.status == TaskStatus.DONE
    val colors = MaterialTheme.colorScheme
    val weight = score?.score?.toFloat() ?: when (task.priority) {
        Priority.HIGH -> 1f
        Priority.MEDIUM -> 0.6f
        Priority.LOW -> 0.3f
    }
    val ruleColor = when {
        done -> colors.outlineVariant
        overdue -> colors.error
        weight >= URGENT_SCORE -> colors.primary
        else -> colors.outline
    }
    val meta = listOfNotNull(task.dueAt?.let { formatDate(it) }, formatDuration(task.estimatedMinutes)).joinToString(" · ")
    val badge = when {
        done -> null
        overdue -> R.string.task_overdue
        score != null && task.dueAt?.toLocalDate() == LocalDate.now() -> R.string.task_due_today
        score != null && score.score >= URGENT_SCORE -> R.string.task_urgent
        else -> null
    }
    Row(
        modifier.clickable(onClick = onClick).padding(start = 20.dp, end = 8.dp).height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(3.dp).height(48.dp), contentAlignment = Alignment.BottomStart) {
            Box(Modifier.width(3.dp).fillMaxHeight(weight.coerceIn(0.25f, 1f)).background(ruleColor, RoundedCornerShape(2.dp)))
        }
        Column(Modifier.weight(1f).padding(start = 16.dp, top = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                task.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (done) colors.onSurfaceVariant else colors.onSurface,
                textDecoration = if (done) TextDecoration.LineThrough else null,
            )
            reason?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.primary) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SubjectDot(subjectColor, size = 8.dp)
                Text(meta, style = MaterialTheme.typography.labelSmall, color = if (overdue) colors.error else colors.onSurfaceVariant)
                badge?.let {
                    Text(
                        stringResource(it),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (overdue) colors.error else colors.primary,
                    )
                }
            }
        }
        val label = stringResource(if (done) R.string.task_mark_todo else R.string.task_mark_done, task.title)
        Checkbox(checked = done, onCheckedChange = onToggle, modifier = Modifier.semantics { contentDescription = label })
    }
}
