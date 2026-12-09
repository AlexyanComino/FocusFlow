package com.example.focusflow.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusflow.core.DispatcherProvider
import com.example.focusflow.core.UiState
import com.example.focusflow.data.auth.AuthRepository
import com.example.focusflow.domain.ReminderScheduler
import com.example.focusflow.domain.computeStats
import com.example.focusflow.domain.workStreakDays
import com.example.focusflow.domain.repository.TaskRepository
import com.example.focusflow.domain.repository.WorkSessionRepository
import java.time.Instant
import java.time.ZoneId
import com.example.focusflow.domain.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileData(
    val name: String = "",
    val email: String = "",
    val weeklyGoalMinutes: Int = 600,
    val bio: String = "",
    val avatarIndex: Int = 0,
    val profileImageUri: String? = null,
    val streakDays: Int = 0,
    val totalFocusMinutes: Int = 0,
    val completedTasks: Int = 0,
    val notificationsEnabled: Boolean = true,
    val dailyFocusGoalMinutes: Int = 25,
    val appearanceMode: String = "System default",
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val dispatchers: DispatcherProvider,
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
    private val taskRepository: TaskRepository,
    private val sessionRepository: WorkSessionRepository,
    private val reminders: ReminderScheduler,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<ProfileData>>(UiState.Loading)
    val uiState: StateFlow<UiState<ProfileData>> = _uiState.asStateFlow()

    private var currentData = ProfileData(notificationsEnabled = reminders.enabled)

    init {
        loadProfile()
    }

    fun loadProfile() {
        _uiState.value = UiState.Loading
        viewModelScope.launch {
            profileRepository.getProfile()
                .onSuccess {
                    currentData = currentData.copy(
                        name = it.displayName,
                        email = it.email,
                        weeklyGoalMinutes = it.weeklyGoalMinutes,
                    )
                    // The headline numbers are best effort: a failure here must not hide the profile.
                    val tasks = taskRepository.getTasks().getOrNull()
                    val sessions = sessionRepository.getAllSessions().getOrNull()
                    if (tasks != null && sessions != null) {
                        val now = Instant.now()
                        val zone = ZoneId.systemDefault()
                        val stats = computeStats(tasks, sessions, it.weeklyGoalMinutes, now, zone)
                        currentData = currentData.copy(
                            streakDays = workStreakDays(sessions, now, zone),
                            totalFocusMinutes = stats.totalMinutes,
                            completedTasks = stats.completedTotal,
                        )
                    }
                    _uiState.value = UiState.Success(currentData)
                }
                .onFailure { _uiState.value = UiState.Error(it.message ?: "Could not load profile") }
        }
    }

    /** Persists name and weekly goal; [onDone] gets the outcome so the UI can react. */
    fun updateProfileDetails(
        name: String,
        weeklyGoalMinutes: Int,
        bio: String,
        avatarIndex: Int,
        profileImageUri: String?,
        onDone: (Result<Unit>) -> Unit,
    ) {
        viewModelScope.launch {
            val result = profileRepository.updateProfile(name, weeklyGoalMinutes)
            if (result.isSuccess) {
                // bio and avatar are not stored in `profiles` yet: kept in memory only.
                currentData = currentData.copy(
                    name = name.trim(),
                    weeklyGoalMinutes = weeklyGoalMinutes,
                    bio = bio,
                    avatarIndex = avatarIndex,
                    profileImageUri = profileImageUri,
                )
                _uiState.value = UiState.Success(currentData)
            }
            onDone(result)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        // Turning off cancels scheduled reminders; turning on schedules again when the task list loads.
        reminders.setEnabled(enabled)
        currentData = currentData.copy(notificationsEnabled = enabled)
        _uiState.value = UiState.Success(currentData)
    }

    fun setDailyFocusGoal(minutes: Int) {
        currentData = currentData.copy(dailyFocusGoalMinutes = minutes)
        _uiState.value = UiState.Success(currentData)
    }

    fun setAppearanceMode(mode: String) {
        currentData = currentData.copy(appearanceMode = mode)
        _uiState.value = UiState.Success(currentData)
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.signOut()
        }
    }
}
