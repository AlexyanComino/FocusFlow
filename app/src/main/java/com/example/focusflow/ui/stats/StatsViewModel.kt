package com.example.focusflow.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusflow.core.UiState
import com.example.focusflow.domain.EstimateAccuracy
import com.example.focusflow.domain.estimateAccuracy
import com.example.focusflow.domain.ProjectProgress
import com.example.focusflow.domain.Stats
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.domain.projectProgress
import com.example.focusflow.domain.repository.ProjectRepository
import com.example.focusflow.domain.repository.SubjectRepository
import com.example.focusflow.domain.computeStats
import com.example.focusflow.domain.repository.ProfileRepository
import com.example.focusflow.domain.repository.TaskRepository
import com.example.focusflow.domain.repository.WorkSessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class StatsContent(
    val stats: Stats,
    val subjects: List<Subject>,
    val projects: List<ProjectProgress>,
    val accuracy: Map<String, EstimateAccuracy>,
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val tasks: TaskRepository,
    private val sessions: WorkSessionRepository,
    private val profile: ProfileRepository,
    private val subjects: SubjectRepository,
    private val projects: ProjectRepository,
    private val clock: Clock,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<StatsContent>>(UiState.Loading)
    val uiState: StateFlow<UiState<StatsContent>> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = runCatching {
                coroutineScope {
                    val allTasks = async { tasks.getTasks().getOrThrow() }
                    val allSessions = async { sessions.getAllSessions().getOrThrow() }
                    val userProfile = async { profile.getProfile().getOrThrow() }
                    val allSubjects = async { subjects.getSubjects().getOrThrow() }
                    val allProjects = async { projects.getProjects().getOrThrow() }
                    StatsContent(
                        computeStats(
                            allTasks.await(),
                            allSessions.await(),
                            userProfile.await().weeklyGoalMinutes,
                            clock.instant(),
                            clock.zone,
                        ),
                        allSubjects.await(),
                        projectProgress(allProjects.await(), allTasks.await()),
                        estimateAccuracy(allTasks.await(), allSessions.await()),
                    )
                }
            }.fold(
                onSuccess = { UiState.Success(it) },
                // A failed refresh keeps what is already on screen.
                onFailure = { _uiState.value as? UiState.Success ?: UiState.Error(it.message.orEmpty()) },
            )
        }
    }
}
