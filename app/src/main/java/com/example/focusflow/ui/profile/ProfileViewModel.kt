package com.example.focusflow.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusflow.core.DispatcherProvider
import com.example.focusflow.core.UiState
import com.example.focusflow.data.auth.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ProfileData(
    val name: String = "Alex Morgan",
    val email: String = "alex.morgan@focusflow.app",
    val bio: String = "Focus & Productivity Enthusiast",
    val avatarIndex: Int = 0,
    val profileImageUri: String? = null,
    val streakDays: Int = 7,
    val focusHours: String = "12.5h",
    val completedTasks: Int = 42,
    val notificationsEnabled: Boolean = true,
    val dailyFocusGoalMinutes: Int = 25,
    val appearanceMode: String = "System default",
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val dispatchers: DispatcherProvider,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<ProfileData>>(UiState.Loading)
    val uiState: StateFlow<UiState<ProfileData>> = _uiState.asStateFlow()

    private var currentData = ProfileData()

    init {
        loadProfile()
    }

    private fun loadProfile() {
        viewModelScope.launch {
            withContext(dispatchers.default) {
                // Initial data load simulation
            }
            _uiState.value = UiState.Success(currentData)
        }
    }

    fun updateProfileDetails(
        name: String,
        email: String,
        bio: String,
        avatarIndex: Int,
        profileImageUri: String?,
    ) {
        currentData = currentData.copy(
            name = name.ifBlank { currentData.name },
            email = email.ifBlank { currentData.email },
            bio = bio,
            avatarIndex = avatarIndex,
            profileImageUri = profileImageUri,
        )
        _uiState.value = UiState.Success(currentData)
    }

    fun setNotificationsEnabled(enabled: Boolean) {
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
