package com.example.focusflow.ui.tasks

import com.example.focusflow.domain.model.TaskStatus
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusflow.core.UiState
import com.example.focusflow.domain.PlannedBlock
import com.example.focusflow.domain.ReminderScheduler
import com.example.focusflow.domain.refresh
import com.example.focusflow.domain.model.Project
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.WorkSession
import com.example.focusflow.domain.repository.ProjectRepository
import com.example.focusflow.domain.repository.SubjectRepository
import com.example.focusflow.domain.repository.TaskRepository
import com.example.focusflow.domain.repository.WorkSessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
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
    private val reminders: ReminderScheduler,
    private val clock: Clock,
) : ViewModel() {

    private val taskId: String = checkNotNull(savedStateHandle["taskId"]) // TaskDetailRoute.taskId; toRoute() needs Android Bundle in tests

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
                // A failed refresh keeps what is already on screen.
                onFailure = { _uiState.value as? UiState.Success ?: UiState.Error(it.message.orEmpty()) },
            )
        }
    }

    fun setStatus(status: TaskStatus) = write { tasks.setTaskStatus(taskId, status) }

    fun plan(blocks: List<PlannedBlock>) = write { sessions.planSessions(taskId, blocks) }

    fun move(sessionId: String, block: PlannedBlock) = write { sessions.moveSession(sessionId, block) }

    fun deleteSession(sessionId: String) = write { sessions.deleteSession(sessionId) }

    private fun write(call: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            call()
                .onSuccess {
                    load()
                    reminders.refresh(tasks, sessions, clock.instant())
                }
                .onFailure { _messages.send(it.message.orEmpty()) }
        }
    }

    fun delete(onSuccess: () -> Unit) {
        viewModelScope.launch {
            tasks.deleteTask(taskId)
                .onSuccess {
                    reminders.refresh(tasks, sessions, clock.instant()) // before leaving ends this scope
                    onSuccess()
                }
                .onFailure { _messages.send(it.message.orEmpty()) }
        }
    }
}
