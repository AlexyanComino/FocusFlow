package com.example.focusflow.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusflow.data.OnboardingStore
import com.example.focusflow.data.auth.AuthRepository
import com.example.focusflow.data.auth.AuthStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class MainViewModel @Inject constructor(
    authRepository: AuthRepository,
    private val onboarding: OnboardingStore,
) : ViewModel() {

    val authStatus: StateFlow<AuthStatus> = authRepository.authStatus
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AuthStatus.Loading,
        )

    val passwordRecovery: StateFlow<Boolean> = authRepository.passwordRecovery

    val onboardingDone: StateFlow<Boolean> = onboarding.done

    fun finishOnboarding() = onboarding.markDone()
}
