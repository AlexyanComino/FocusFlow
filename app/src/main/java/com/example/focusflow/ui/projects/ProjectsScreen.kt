package com.example.focusflow.ui.projects

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.focusflow.R
import com.example.focusflow.domain.model.Project
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.ui.components.DueDatePickerDialog
import com.example.focusflow.ui.components.EmptyState
import com.example.focusflow.ui.components.UiStateContent
import com.example.focusflow.ui.components.endOfDay
import com.example.focusflow.ui.components.formatDate
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsScreen(
    onNavigateBack: () -> Unit,
    onOpenProject: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProjectsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { viewModel.messages.collect { snackbar.showSnackbar(it) } }

    // Project with blank id = create
    var editing by rememberSaveable { mutableStateOf<Project?>(null) }
    var deleting by rememberSaveable { mutableStateOf<Project?>(null) }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.projects_title)) },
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
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = Project("", "", null, null) }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.projects_add))
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        UiStateContent(state, onRetry = viewModel::load, modifier = Modifier.padding(padding)) { content ->
            if (content.projects.isEmpty()) {
                EmptyState(stringResource(R.string.projects_empty))
            } else {
                LazyColumn {
                    items(content.projects, key = { it.id }) { project ->
                        ProjectRow(
                            modifier = Modifier.animateItem(),
                            project = project,
                            subjectName = content.subjects.firstOrNull { it.id == project.subjectId }?.name,
                            onClick = { onOpenProject(project.id) },
                            onEdit = { editing = project },
                            onDelete = { deleting = project },
                        )
                    }
                }
            }
        }
    }

    editing?.let { project ->
        val subjects = (state as? com.example.focusflow.core.UiState.Success)?.data?.subjects.orEmpty()
        ProjectDialog(
            project = project,
            subjects = subjects,
            onDismiss = { editing = null },
            onSave = { name, subjectId, dueAt ->
                viewModel.save(project.id.ifEmpty { null }, name, subjectId, dueAt) { editing = null }
            },
        )
    }

    deleting?.let { project ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.projects_delete_title, project.name)) },
            text = { Text(stringResource(R.string.projects_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(project.id)
                    deleting = null
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) {
                    Text(stringResource(R.string.profile_action_cancel))
                }
            },
        )
    }
}

@Composable
private fun ProjectRow(
    project: Project,
    modifier: Modifier,
    subjectName: String?,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(project.name, style = MaterialTheme.typography.bodyLarge)
            val details = listOfNotNull(subjectName, project.dueAt?.let { formatDate(it) }).joinToString(" · ")
            if (details.isNotEmpty()) {
                Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        IconButton(onClick = onEdit) {
            Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.action_edit))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectDialog(
    project: Project,
    subjects: List<Subject>,
    onDismiss: () -> Unit,
    onSave: (name: String, subjectId: String?, dueAt: Instant?) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(project.name) }
    var subjectId by rememberSaveable { mutableStateOf(project.subjectId) }
    var dueAt by rememberSaveable { mutableStateOf(project.dueAt) }
    var menuOpen by remember { mutableStateOf(false) }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    val noSubject = stringResource(R.string.subject_none)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (project.id.isEmpty()) R.string.projects_add else R.string.projects_edit))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 150) name = it },
                    label = { Text(stringResource(R.string.profile_label_name)) },
                    singleLine = true,
                )
                ExposedDropdownMenuBox(expanded = menuOpen, onExpandedChange = { menuOpen = it }) {
                    OutlinedTextField(
                        value = subjects.firstOrNull { it.id == subjectId }?.name ?: noSubject,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.subjects_title)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(menuOpen) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(noSubject) },
                            onClick = { subjectId = null; menuOpen = false },
                        )
                        subjects.forEach { s ->
                            DropdownMenuItem(
                                text = { Text(s.name) },
                                onClick = { subjectId = s.id; menuOpen = false },
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { pickingDate = true }) {
                        Text(dueAt?.let { formatDate(it) } ?: stringResource(R.string.due_date_none))
                    }
                    if (dueAt != null) {
                        TextButton(onClick = { dueAt = null }) { Text(stringResource(R.string.action_clear)) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, subjectId, dueAt) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.profile_action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.profile_action_cancel)) }
        },
    )

    if (pickingDate) {
        DueDatePickerDialog(
            initial = dueAt,
            onDismiss = { pickingDate = false },
            onPick = { dueAt = it.endOfDay(); pickingDate = false },
        )
    }
}
