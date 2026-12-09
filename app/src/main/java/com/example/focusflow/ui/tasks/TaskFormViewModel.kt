package com.example.focusflow.ui.tasks

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.focusflow.core.UiState
import com.example.focusflow.domain.model.Project
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskInput
import com.example.focusflow.domain.repository.ProjectRepository
import com.example.focusflow.domain.repository.SubjectRepository
import com.example.focusflow.domain.repository.TaskRepository
import com.example.focusflow.ui.navigation.TaskFormRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** [task] is null when creating. */
data class TaskFormContent(val task: Task?, val subjects: List<Subject>, val projects: List<Project>)

@HiltViewModel
class TaskFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val tasks: TaskRepository,
    private val subjects: SubjectRepository,
    private val projects: ProjectRepository,
) : ViewModel() {

    private val taskId = savedStateHandle.toRoute<TaskFormRoute>().taskId

    private val _uiState = MutableStateFlow<UiState<TaskFormContent>>(UiState.Loading)
    val uiState: StateFlow<UiState<TaskFormContent>> = _uiState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = runCatching {
                TaskFormContent(
                    task = taskId?.let { tasks.getTask(it).getOrThrow() },
                    subjects = subjects.getSubjects().getOrThrow(),
                    projects = projects.getProjects().getOrThrow(),
                )
            }.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message.orEmpty()) },
            )
        }
    }

    fun save(input: TaskInput, onSuccess: () -> Unit) {
        viewModelScope.launch {
            (if (taskId == null) tasks.createTask(input) else tasks.updateTask(taskId, input))
                .onSuccess { onSuccess() }
                .onFailure { _messages.send(it.message.orEmpty()) }
        }
    }
}
