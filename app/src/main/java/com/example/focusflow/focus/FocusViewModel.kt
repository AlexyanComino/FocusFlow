package com.example.focusflow.focus

import kotlinx.coroutines.flow.update
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusflow.core.UiState
import com.example.focusflow.domain.FocusConfig
import com.example.focusflow.domain.FocusTimerState
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class FocusViewModel @Inject constructor(
    private val controller: FocusTimerController,
    private val tasks: TaskRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    val timer: StateFlow<FocusTimerState> = controller.state
    val clock: StateFlow<Long> = controller.clock

    private val _tasks = MutableStateFlow<UiState<List<Task>>>(UiState.Loading)
    /** Open tasks the user can work on. */
    val openTasks: StateFlow<UiState<List<Task>>> = _tasks.asStateFlow()

    private val _selectedTask = MutableStateFlow<Task?>(null)
    val selectedTask: StateFlow<Task?> = _selectedTask.asStateFlow()

    init {
        load()
    }

    fun load() {
        controller.recoverInterrupted()
        viewModelScope.launch {
            tasks.getTasks()
                .onSuccess { list ->
                    val open = list.filter { it.status != TaskStatus.DONE }
                    // Forget a selection that was finished or deleted elsewhere.
                    _selectedTask.update { picked -> open.firstOrNull { it.id == picked?.id } }
                    _tasks.value = UiState.Success(open)
                }
                .onFailure { if (_tasks.value !is UiState.Success) _tasks.value = UiState.Error(it.message.orEmpty()) }
        }
    }

    fun selectTask(task: Task) {
        _selectedTask.value = task
    }

    fun configure(config: FocusConfig) = controller.configure(config)

    fun start() {
        val task = selectedTask.value ?: return
        controller.start(task.id)
        FocusTimerService.start(context)
        // Best effort: the timer matters more than the status.
        if (task.status == TaskStatus.TODO) viewModelScope.launch { tasks.setTaskStatus(task.id, TaskStatus.IN_PROGRESS) }
    }

    fun pause() = controller.pause()
    fun resume() = controller.resume()
    fun stop() = controller.stop()
    fun skipBreak() = controller.skipBreak()
}
