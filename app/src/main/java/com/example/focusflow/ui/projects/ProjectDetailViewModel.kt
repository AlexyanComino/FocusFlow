package com.example.focusflow.ui.projects

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.focusflow.core.UiState
import com.example.focusflow.domain.model.Project
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.repository.ProjectRepository
import com.example.focusflow.domain.repository.TaskRepository
import com.example.focusflow.ui.navigation.ProjectDetailRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProjectDetail(val project: Project, val tasks: List<Task>)

@HiltViewModel
class ProjectDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val projects: ProjectRepository,
    private val tasks: TaskRepository,
) : ViewModel() {

    private val projectId = savedStateHandle.toRoute<ProjectDetailRoute>().projectId

    private val _uiState = MutableStateFlow<UiState<ProjectDetail>>(UiState.Loading)
    val uiState: StateFlow<UiState<ProjectDetail>> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = projects.getProject(projectId)
                .mapCatching { ProjectDetail(it, tasks.getTasks(projectId).getOrThrow()) }
                .fold(
                    onSuccess = { UiState.Success(it) },
                    onFailure = { UiState.Error(it.message.orEmpty()) },
                )
        }
    }
}
