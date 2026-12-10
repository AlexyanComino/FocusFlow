package com.example.focusflow.ui.profile

import com.example.focusflow.data.ProfileExtrasStore
import com.example.focusflow.data.ProfileExtras
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusflow.core.DispatcherProvider
import com.example.focusflow.core.UiState
import com.example.focusflow.data.Appearance
import com.example.focusflow.data.SettingsStore
import com.example.focusflow.data.auth.AuthRepository
import com.example.focusflow.focus.FocusTimerController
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
    val focusMinutes: Int = SettingsStore.DEFAULT_FOCUS_MINUTES,
    val appearance: Appearance = Appearance.SYSTEM,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val dispatchers: DispatcherProvider,
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
    private val taskRepository: TaskRepository,
    private val sessionRepository: WorkSessionRepository,
    private val reminders: ReminderScheduler,
    private val settings: SettingsStore,
    private val timer: FocusTimerController,
    private val extras: ProfileExtrasStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<ProfileData>>(UiState.Loading)
    val uiState: StateFlow<UiState<ProfileData>> = _uiState.asStateFlow()

    private var currentData = ProfileData(
        notificationsEnabled = reminders.enabled,
        focusMinutes = settings.focusMinutes.value,
        appearance = settings.appearance.value,
    )

    init {
        loadProfile()
    }

    /** Also called when the tab is shown again; keeps the current content while refreshing. */
    fun loadProfile() {
        if (_uiState.value !is UiState.Success) _uiState.value = UiState.Loading
        viewModelScope.launch {
            profileRepository.getProfile()
                .onSuccess {
                    val saved = extras.load(it.email)
                    currentData = currentData.copy(
                        bio = saved.bio,
                        avatarIndex = saved.avatarIndex,
                        profileImageUri = saved.imageUri,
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
                .onFailure {
                    if (_uiState.value !is UiState.Success) _uiState.value = UiState.Error(it.message.orEmpty())
                }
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
                extras.save(currentData.email, ProfileExtras(bio, avatarIndex, profileImageUri))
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

    fun changePassword(newPassword: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(authRepository.changePassword(newPassword)) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        // Turning off cancels scheduled reminders; turning on schedules again when the task list loads.
        reminders.setEnabled(enabled)
        currentData = currentData.copy(notificationsEnabled = enabled)
        _uiState.value = UiState.Success(currentData)
    }

    /** Length of a focus session; applied to the timer when it is idle, and kept for next time. */
    fun setFocusMinutes(minutes: Int) {
        timer.configure(timer.state.value.config.copy(workMinutes = minutes))
        currentData = currentData.copy(focusMinutes = minutes)
        _uiState.value = UiState.Success(currentData)
    }

    fun setAppearance(value: Appearance) {
        settings.setAppearance(value)
        currentData = currentData.copy(appearance = value)
        _uiState.value = UiState.Success(currentData)
    }

    fun logout() {
        viewModelScope.launch {
            // Nothing of this account may keep running: save the time worked while still signed in.
            timer.stop()?.join()
            reminders.schedule(emptyList())
            authRepository.signOut()
        }
    }
}
