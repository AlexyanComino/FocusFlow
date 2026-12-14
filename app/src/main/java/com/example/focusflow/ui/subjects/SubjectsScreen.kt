package com.example.focusflow.ui.subjects

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.focusflow.R
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.ui.components.EmptyState
import com.example.focusflow.ui.components.SubjectDot
import com.example.focusflow.ui.components.UiStateContent

val SubjectColors = listOf(
    "#6750A4", "#D0021B", "#F5A623", "#7ED321", "#50E3C2", "#4A90E2", "#BD10E0", "#8B572A",
)

fun parseColor(hex: String): Color = Color(hex.removePrefix("#").toLong(16) or 0xFF000000)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SubjectsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { viewModel.messages.collect { snackbar.showSnackbar(it) } }

    // null = closed, Subject with blank id = create
    var editing by rememberSaveable { mutableStateOf<Subject?>(null) }
    var deleting by rememberSaveable { mutableStateOf<Subject?>(null) }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.subjects_title)) },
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
            FloatingActionButton(onClick = { editing = Subject("", "", SubjectColors.first()) }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.subjects_add))
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        UiStateContent(state, onRetry = viewModel::load, modifier = Modifier.padding(padding)) { subjects ->
            if (subjects.isEmpty()) {
                EmptyState(stringResource(R.string.subjects_empty))
            } else {
                LazyColumn {
                    items(subjects, key = { it.id }) { subject ->
                        SubjectRow(subject, Modifier.animateItem(), onEdit = { editing = subject }, onDelete = { deleting = subject })
                    }
                }
            }
        }
    }

    editing?.let { subject ->
        SubjectDialog(
            subject = subject,
            onDismiss = { editing = null },
            onSave = { name, color ->
                viewModel.save(subject.id.ifEmpty { null }, name, color) { editing = null }
            },
        )
    }

    deleting?.let { subject ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.subjects_delete_title, subject.name)) },
            text = { Text(stringResource(R.string.subjects_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(subject.id)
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
private fun SubjectRow(subject: Subject, modifier: Modifier, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SubjectDot(subject.color, size = 20.dp)
        Spacer(Modifier.width(16.dp))
        Text(subject.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        IconButton(onClick = onEdit) {
            Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.action_edit))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete))
        }
    }
}

@Composable
private fun SubjectDialog(
    subject: Subject,
    onDismiss: () -> Unit,
    onSave: (name: String, color: String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(subject.name) }
    var color by rememberSaveable { mutableStateOf(subject.color) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (subject.id.isEmpty()) R.string.subjects_add else R.string.subjects_edit))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 100) name = it },
                    label = { Text(stringResource(R.string.profile_label_name)) },
                    singleLine = true,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                    SubjectColors.forEach { hex ->
                        // 40dp touch target around a 28dp swatch.
                        Box(
                            Modifier
                                .size(40.dp)
                                .selectable(selected = hex == color, role = Role.RadioButton, onClick = { color = hex })
                                .semantics { contentDescription = hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            Spacer(
                                Modifier
                                    .size(28.dp)
                                    .background(parseColor(hex), CircleShape)
                                    .border(
                                        width = if (hex == color) 3.dp else 0.dp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        shape = CircleShape,
                                    ),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, color) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.profile_action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.profile_action_cancel)) }
        },
    )
}
