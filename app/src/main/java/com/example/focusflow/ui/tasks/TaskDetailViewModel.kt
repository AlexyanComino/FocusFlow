package com.example.focusflow.ui.tasks

import com.example.focusflow.domain.model.TaskStatus
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.focusflow.core.UiState
import com.example.focusflow.domain.PlannedBlock
import com.example.focusflow.domain.model.Project
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.WorkSession
import com.example.focusflow.domain.repository.ProjectRepository
import com.example.focusflow.domain.repository.SubjectRepository
import com.example.focusflow.domain.repository.TaskRepository
import com.example.focusflow.domain.repository.WorkSessionRepository
import com.example.focusflow.ui.navigation.TaskDetailRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class TaskDetail(
    val task: Task,
    val subject: Subject?,
    val project: Project?,
    val sessions: List<WorkSession>,
)

@HiltViewModel
class TaskDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val tasks: TaskRepository,
    private val subjects: SubjectRepository,
    private val projects: ProjectRepository,
    private val sessions: WorkSessionRepository,
) : ViewModel() {

    private val taskId = savedStateHandle.toRoute<TaskDetailRoute>().taskId

    private val _uiState = MutableStateFlow<UiState<TaskDetail>>(UiState.Loading)
    val uiState: StateFlow<UiState<TaskDetail>> = _uiState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    init {
        load()
    }

    /** Also called when coming back from the edit form. */
    fun load() {
        viewModelScope.launch {
            _uiState.value = runCatching {
                val task = tasks.getTask(taskId).getOrThrow()
                TaskDetail(
                    task = task,
                    subject = task.subjectId?.let { id -> subjects.getSubjects().getOrThrow().firstOrNull { it.id == id } },
                    project = task.projectId?.let { projects.getProject(it).getOrThrow() },
                    sessions = sessions.getSessionsForTask(taskId).getOrThrow(),
                )
            }.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message.orEmpty()) },
            )
        }
    }

    fun setStatus(status: TaskStatus) = write { tasks.setTaskStatus(taskId, status) }

    fun plan(blocks: List<PlannedBlock>) = write { sessions.planSessions(taskId, blocks) }

    fun move(sessionId: String, block: PlannedBlock) = write { sessions.moveSession(sessionId, block) }

    fun deleteSession(sessionId: String) = write { sessions.deleteSession(sessionId) }

    private fun write(call: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            call().onSuccess { load() }.onFailure { _messages.send(it.message.orEmpty()) }
        }
    }

    fun delete(onSuccess: () -> Unit) {
        viewModelScope.launch {
            tasks.deleteTask(taskId)
                .onSuccess { onSuccess() }
                .onFailure { _messages.send(it.message.orEmpty()) }
        }
    }
}
