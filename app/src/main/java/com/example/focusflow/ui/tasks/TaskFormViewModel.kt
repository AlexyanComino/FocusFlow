package com.example.focusflow.ui.tasks

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusflow.core.UiState
import com.example.focusflow.domain.EstimateAccuracy
import com.example.focusflow.domain.ReminderScheduler
import com.example.focusflow.domain.estimateAccuracy
import com.example.focusflow.domain.model.Project
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskInput
import com.example.focusflow.domain.repository.ProjectRepository
import com.example.focusflow.domain.repository.SubjectRepository
import com.example.focusflow.domain.repository.TaskRepository
import com.example.focusflow.domain.repository.WorkSessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** [task] is null when creating. [accuracy] is per subject id. */
data class TaskFormContent(
    val task: Task?,
    val subjects: List<Subject>,
    val projects: List<Project>,
    val accuracy: Map<String, EstimateAccuracy>,
)

@HiltViewModel
class TaskFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val tasks: TaskRepository,
    private val subjects: SubjectRepository,
    private val projects: ProjectRepository,
    private val sessions: WorkSessionRepository,
    private val reminders: ReminderScheduler,
) : ViewModel() {

    val remindersEnabled: Boolean get() = reminders.enabled

    private val taskId = savedStateHandle.get<String>("taskId") // TaskFormRoute.taskId; toRoute() needs Android Bundle in tests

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
                    // The hint is optional: without history the form still opens.
                    accuracy = estimateAccuracy(
                        tasks.getTasks().getOrDefault(emptyList()),
                        sessions.getAllSessions().getOrDefault(emptyList()),
                    ),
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
