package com.example.focusflow.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusflow.core.UiState
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.repository.SubjectRepository
import com.example.focusflow.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TaskListContent(val tasks: List<Task>, val subjects: List<Subject>)

@HiltViewModel
class TaskListViewModel @Inject constructor(
    private val tasks: TaskRepository,
    private val subjects: SubjectRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<TaskListContent>>(UiState.Loading)
    val uiState: StateFlow<UiState<TaskListContent>> = _uiState.asStateFlow()

    init {
        load()
    }

    /** Also called when the screen resumes, so edits made elsewhere show up. */
    fun load() {
        viewModelScope.launch {
            _uiState.value = runCatching {
                TaskListContent(tasks.getTasks().getOrThrow(), subjects.getSubjects().getOrThrow())
            }.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message.orEmpty()) },
            )
        }
    }
}
