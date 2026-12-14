package com.example.focusflow.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusflow.core.UiState
import com.example.focusflow.domain.PlanSuggester
import com.example.focusflow.domain.PriorityCalculator
import com.example.focusflow.domain.PriorityScore
import com.example.focusflow.domain.ReminderScheduler
import com.example.focusflow.domain.TaskFilter
import com.example.focusflow.domain.TaskSort
import com.example.focusflow.domain.TaskSuggestion
import com.example.focusflow.domain.buildReminders
import com.example.focusflow.domain.filterAndSort
import com.example.focusflow.domain.model.Project
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.WorkSession
import com.example.focusflow.domain.refresh
import com.example.focusflow.domain.repository.ProjectRepository
import com.example.focusflow.domain.repository.SubjectRepository
import com.example.focusflow.domain.repository.TaskRepository
import com.example.focusflow.domain.repository.WorkSessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskListContent(
    val tasks: List<Task>,
    val subjects: List<Subject>,
    val projects: List<Project>,
    val scores: Map<String, PriorityScore> = emptyMap(),
    val suggestions: List<TaskSuggestion> = emptyList(),
    val filter: TaskFilter = TaskFilter(),
    val sort: TaskSort = TaskSort.SMART,
) {
    val visibleTasks: List<Task> get() = tasks.filterAndSort(filter, sort) { scores[it.id]?.score ?: 0.0 }
}

@HiltViewModel
class TaskListViewModel @Inject constructor(
    private val tasks: TaskRepository,
    private val subjects: SubjectRepository,
    private val projects: ProjectRepository,
    private val priority: PriorityCalculator,
    private val sessions: WorkSessionRepository,
    private val clock: Clock,
    private val reminders: ReminderScheduler,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<TaskListContent>>(UiState.Loading)
    val uiState: StateFlow<UiState<TaskListContent>> = _uiState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private val suggester = PlanSuggester()
    private val dismissed = mutableSetOf<String>()

    init {
        load()
    }

    /** Also called when the screen resumes, so edits made elsewhere show up. Keeps filter and sort. */
    fun load() {
        viewModelScope.launch {
            runCatching {
                coroutineScope {
                    val t = async { tasks.getTasks().getOrThrow() }
                    val s = async { subjects.getSubjects().getOrThrow() }
                    val p = async { projects.getProjects().getOrThrow() }
                    val all = async { sessions.getAllSessions().getOrThrow() }
                    val loadedTasks = t.await()
                    val loadedSessions = all.await()
                    val loadedSubjects = s.await()
                    val loadedProjects = p.await()
                    val scores = scoresOf(loadedTasks)
                    reminders.schedule(buildReminders(loadedTasks, loadedSessions, clock.instant()))
                    val previous = (_uiState.value as? UiState.Success)?.data
                    TaskListContent(
                        loadedTasks, loadedSubjects, loadedProjects, scores, suggestionsOf(loadedTasks, loadedSessions, scores),
                        previous?.filter ?: TaskFilter(), previous?.sort ?: TaskSort.SMART,
                    )
                }
            }.onSuccess {
                _uiState.value = UiState.Success(it)
            }.onFailure {
                // Keep showing the current list on a background refresh failure.
                if (_uiState.value !is UiState.Success) _uiState.value = UiState.Error(it.message.orEmpty())
            }
        }
    }

    /** Recomputes scores as time passes, which can reorder the smart view. */
    fun refreshScores() = updateContent { it.copy(scores = scoresOf(it.tasks)) }

    private fun suggestionsOf(t: List<Task>, all: List<WorkSession>, scores: Map<String, PriorityScore>) =
        suggester.suggest(t, all, scores, clock.instant(), clock.zone).filter { it.task.id !in dismissed }

    fun dismissSuggestion(taskId: String) {
        dismissed += taskId
        updateContent { it.copy(suggestions = it.suggestions.filter { s -> s.task.id != taskId }) }
    }

    fun acceptSuggestion(suggestion: TaskSuggestion) {
        viewModelScope.launch {
            sessions.planSessions(suggestion.task.id, suggestion.blocks)
                .onSuccess { load() }
                .onFailure { _messages.send(it.message.orEmpty()) }
        }
    }

    private fun scoresOf(list: List<Task>) = list.associate { it.id to priority.score(it) }

    fun setFilter(filter: TaskFilter) = updateContent { it.copy(filter = filter) }

    fun setSort(sort: TaskSort) = updateContent { it.copy(sort = sort) }

    /** Updates the list immediately, and reverts it if the backend call fails. */
    fun setDone(task: Task, done: Boolean) {
        val status = if (done) TaskStatus.DONE else TaskStatus.TODO
        updateContent { c -> c.copy(tasks = c.tasks.map { if (it.id == task.id) it.copy(status = status) else it }) }
        viewModelScope.launch {
            tasks.setTaskStatus(task.id, status)
                .onSuccess { reminders.refresh(tasks, sessions, clock.instant()) }
                .onFailure { error ->
                    updateContent { c -> c.copy(tasks = c.tasks.map { if (it.id == task.id) task else it }) }
                    _messages.send(error.message.orEmpty())
                }
        }
    }

    private fun updateContent(transform: (TaskListContent) -> TaskListContent) {
        _uiState.update { state -> if (state is UiState.Success) UiState.Success(transform(state.data)) else state }
    }
}
