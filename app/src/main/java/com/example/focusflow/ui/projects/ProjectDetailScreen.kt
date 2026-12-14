package com.example.focusflow.ui.projects

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.focusflow.R
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.ui.components.EmptyState
import com.example.focusflow.ui.components.UiStateContent
import com.example.focusflow.ui.components.formatDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProjectDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text((state as? com.example.focusflow.core.UiState.Success)?.data?.project?.name.orEmpty()) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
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
    ) { padding ->
        UiStateContent(state, onRetry = viewModel::load, modifier = Modifier.padding(padding)) { detail ->
            val done = detail.tasks.count { it.status == TaskStatus.DONE }
            Column {
                Column(Modifier.padding(16.dp)) {
                    detail.project.dueAt?.let {
                        Text(stringResource(R.string.project_due, formatDate(it)), style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        pluralStringResource(R.plurals.project_progress, detail.tasks.size, done, detail.tasks.size),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    LinearProgressIndicator(
                        progress = { if (detail.tasks.isEmpty()) 0f else done / detail.tasks.size.toFloat() },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                }
                if (detail.tasks.isEmpty()) {
                    EmptyState(stringResource(R.string.project_no_tasks))
                } else {
                    LazyColumn {
                        items(detail.tasks, key = { it.id }) { task ->
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                headlineContent = { Text(task.title) },
                                supportingContent = task.dueAt?.let { { Text(formatDate(it)) } },
                                trailingContent = { if (task.status == TaskStatus.DONE) Text("✓") },
                            )
                        }
                    }
                }
            }
        }
    }
}
