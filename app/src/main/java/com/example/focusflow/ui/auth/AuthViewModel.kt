package com.example.focusflow.ui.auth

import com.example.focusflow.R
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusflow.data.auth.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// android.util.Patterns is not available in JVM unit tests.
private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

data class AuthUiState(
    val isSignUpMode: Boolean = false,
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val isConfirmPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    /** An input problem found on the device. */
    @StringRes val errorRes: Int? = null,
    /** Why the server refused. */
    val errorMessage: String? = null,
    /** Good news to show, such as that an email is on its way. */
    @StringRes val infoRes: Int? = null,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun toggleAuthMode() {
        _uiState.update {
            it.copy(
                isSignUpMode = !it.isSignUpMode,
                errorMessage = null, errorRes = null, infoRes = null,
            )
        }
    }

    fun onNameChange(name: String) {
        if (name.length <= 100) {
            _uiState.update { it.copy(name = name, errorMessage = null, errorRes = null, infoRes = null) }
        }
    }

    fun onEmailChange(email: String) {
        _uiState.update { it.copy(email = email, errorMessage = null, errorRes = null, infoRes = null) }
    }

    fun onPasswordChange(password: String) {
        _uiState.update { it.copy(password = password, errorMessage = null, errorRes = null, infoRes = null) }
    }

    fun onConfirmPasswordChange(confirmPassword: String) {
        _uiState.update { it.copy(confirmPassword = confirmPassword, errorMessage = null, errorRes = null, infoRes = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun toggleConfirmPasswordVisibility() {
        _uiState.update { it.copy(isConfirmPasswordVisible = !it.isConfirmPasswordVisible) }
    }

    fun resetPassword() {
        val email = _uiState.value.email
        if (_uiState.value.isLoading) return
        if (!EMAIL_REGEX.matches(email)) {
            _uiState.update { it.copy(errorRes = R.string.auth_error_email, infoRes = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, errorRes = null, infoRes = null) }
            authRepository.sendPasswordReset(email).fold(
                onSuccess = { _uiState.update { it.copy(isLoading = false, infoRes = R.string.auth_reset_sent) } },
                onFailure = { error -> _uiState.update { it.copy(isLoading = false, errorMessage = error.message) } },
            )
        }
    }

    /** The second half of a password reset: the link has signed the user in. */
    fun saveNewPassword() {
        val state = _uiState.value
        if (state.isLoading) return
        val problem = when {
            state.password.length < 6 -> R.string.auth_error_password
            state.password != state.confirmPassword -> R.string.auth_error_confirm_password
            else -> null
        }
        if (problem != null) {
            _uiState.update { it.copy(errorRes = problem) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, errorRes = null) }
            authRepository.changePassword(state.password).fold(
                onSuccess = {
                    _uiState.value = AuthUiState()
                    authRepository.setPasswordRecovery(false)
                },
                onFailure = { error -> _uiState.update { it.copy(isLoading = false, errorMessage = error.message) } },
            )
        }
    }

    fun cancelRecovery() {
        _uiState.value = AuthUiState()
        viewModelScope.launch {
            authRepository.signOut()
            authRepository.setPasswordRecovery(false)
        }
    }

    fun submit(onSuccess: () -> Unit) {
        val state = _uiState.value

        if (state.email.isBlank() || !EMAIL_REGEX.matches(state.email)) {
            _uiState.update { it.copy(errorRes = R.string.auth_error_email) }
            return
        }

        if (state.password.length < 6) {
            _uiState.update { it.copy(errorRes = R.string.auth_error_password) }
            return
        }

        if (state.isSignUpMode) {
            if (state.name.isBlank()) {
                _uiState.update { it.copy(errorRes = R.string.auth_error_name) }
                return
            }
            if (state.password != state.confirmPassword) {
                _uiState.update { it.copy(errorRes = R.string.auth_error_confirm_password) }
                return
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, errorRes = null, infoRes = null) }

            val result = if (state.isSignUpMode) {
                authRepository.signUp(state.email, state.password, state.name)
            } else {
                authRepository.signIn(state.email, state.password)
            }

            _uiState.update { it.copy(isLoading = false) }

            result.fold(
                onSuccess = {
                    // The ViewModel outlives the sign-in screen: forget the credentials and the sign-up mode
                    // so the next visit (after signing out) starts clean.
                    _uiState.value = AuthUiState()
                    onSuccess()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(errorMessage = error.message)
                    }
                },
            )
        }
    }

    fun signInWithGoogle() {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, errorRes = null, infoRes = null) }

            authRepository.signInWithGoogle().fold(
                onSuccess = {
                    // The browser opens; the authenticated session returns via the
                    // focusflow://auth deep link and flips authStatus to Authenticated,
                    // which navigates away from this screen automatically.
                    _uiState.update { it.copy(isLoading = false) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = error.message)
                    }
                },
            )
        }
    }
}
