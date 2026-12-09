package com.example.focusflow.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.focusflow.R
import com.example.focusflow.domain.model.Task
import com.example.focusflow.ui.components.EmptyState
import com.example.focusflow.ui.components.UiStateContent
import com.example.focusflow.ui.components.formatDate
import com.example.focusflow.ui.subjects.parseColor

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
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }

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
    ) { padding ->
        UiStateContent(state, onRetry = viewModel::load, modifier = Modifier.padding(padding)) { content ->
            if (content.tasks.isEmpty()) {
                EmptyState(stringResource(R.string.tasks_empty))
            } else {
                LazyColumn {
                    items(content.tasks, key = { it.id }) { task ->
                        TaskRow(task, content.subjects.firstOrNull { it.id == task.subjectId }?.color) {
                            onOpenTask(task.id)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TaskRow(task: Task, subjectColor: String?, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = {
            Spacer(
                Modifier.size(12.dp).background(subjectColor?.let(::parseColor) ?: Color.Gray, CircleShape),
            )
        },
        headlineContent = { Text(task.title) },
        supportingContent = {
            val parts = listOfNotNull(
                task.dueAt?.let { formatDate(it) },
                stringResource(task.priority.labelRes),
                formatDuration(task.estimatedMinutes),
            )
            Text(parts.joinToString(" · "))
        },
    )
}
