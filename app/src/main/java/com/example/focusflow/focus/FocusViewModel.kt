package com.example.focusflow.focus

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
            _tasks.value = tasks.getTasks().fold(
                onSuccess = { list -> UiState.Success(list.filter { it.status != TaskStatus.DONE }) },
                onFailure = { UiState.Error(it.message.orEmpty()) },
            )
        }
    }

    fun selectTask(task: Task) {
        _selectedTask.value = task
    }

    fun configure(config: FocusConfig) = controller.configure(config)

    fun start() {
        controller.start(selectedTask.value?.id ?: return)
        FocusTimerService.start(context)
    }

    fun pause() = controller.pause()
    fun resume() = controller.resume()
    fun stop() = controller.stop()
    fun skipBreak() = controller.skipBreak()
}
