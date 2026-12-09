package com.example.focusflow.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusflow.core.UiState
import com.example.focusflow.domain.model.Project
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.domain.repository.ProjectRepository
import com.example.focusflow.domain.repository.SubjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class ProjectsContent(val projects: List<Project>, val subjects: List<Subject>)

@HiltViewModel
class ProjectsViewModel @Inject constructor(
    private val projects: ProjectRepository,
    private val subjects: SubjectRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<ProjectsContent>>(UiState.Loading)
    val uiState: StateFlow<UiState<ProjectsContent>> = _uiState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            val result = projects.getProjects().mapCatching { p ->
                ProjectsContent(p, subjects.getSubjects().getOrThrow())
            }
            _uiState.value = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message.orEmpty()) },
            )
        }
    }

    /** Creates a project, or updates it when [id] is not null. */
    fun save(id: String?, name: String, subjectId: String?, dueAt: Instant?, onSuccess: () -> Unit) {
        viewModelScope.launch {
            afterWrite(
                if (id == null) projects.createProject(name, subjectId, dueAt)
                else projects.updateProject(id, name, subjectId, dueAt),
                onSuccess,
            )
        }
    }

    fun delete(id: String) {
        viewModelScope.launch { afterWrite(projects.deleteProject(id)) }
    }

    private suspend fun afterWrite(result: Result<Unit>, onSuccess: () -> Unit = {}) {
        result
            .onSuccess {
                onSuccess()
                load()
            }
            .onFailure { _messages.send(it.message.orEmpty()) }
    }
}
