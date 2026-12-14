package com.example.focusflow.data.auth

import com.example.focusflow.data.remote.runCatchingApp
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import io.github.jan.supabase.auth.user.UserInfo
import com.example.focusflow.BuildConfig
import com.example.focusflow.core.AppError
import com.example.focusflow.core.DispatcherProvider
import com.example.focusflow.data.remote.toAppError
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val auth: Auth,
    private val dispatchers: DispatcherProvider,
) : AuthRepository {

    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)

    private val _authStatus = MutableStateFlow<AuthStatus>(AuthStatus.Loading)
    override val authStatus: StateFlow<AuthStatus> = _authStatus.asStateFlow()

    private val isPlaceholderConfig = BuildConfig.SUPABASE_URL.contains("placeholder")

    init {
        if (isPlaceholderConfig) {
            _authStatus.value = AuthStatus.Unauthenticated
        } else {
            // Follow the Supabase session directly so a session imported from a
            // confirmation/OTP deep link (handled in MainActivity) updates the UI.
            observeSession()
        }
    }

    private fun observeSession() {
        scope.launch {
            auth.sessionStatus
                .map { status -> status.toAuthStatus() }
                .collect { _authStatus.value = it }
        }
    }

    private fun SessionStatus.toAuthStatus(): AuthStatus = when (this) {
        is SessionStatus.Authenticated -> AuthStatus.Authenticated(
            email = session.user?.email.orEmpty(),
            name = session.user?.displayName.orEmpty(),
        )
        // The token could not be refreshed (offline, server down). The session is kept and retried,
        // so the user stays signed in and the screens show their own network error.
        is SessionStatus.RefreshFailure -> AuthStatus.Authenticated(email = "", name = "")
        SessionStatus.Initializing -> AuthStatus.Loading
        is SessionStatus.NotAuthenticated -> AuthStatus.Unauthenticated
    }

    private val UserInfo.displayName get() = userMetadata?.get("display_name")?.jsonPrimitive?.contentOrNull

    override suspend fun signIn(email: String, password: String): Result<Unit> {
        return withContext(dispatchers.io) {
            if (isPlaceholderConfig) {
                val derivedName = email.substringBefore("@").replaceFirstChar { it.uppercase() }
                _authStatus.value = AuthStatus.Authenticated(email = email, name = derivedName)
                return@withContext Result.success(Unit)
            }
            try {
                auth.signInWith(Email) {
                    this.email = email
                    this.password = password
                }
                val currentSession = auth.currentSessionOrNull()
                val userEmail = currentSession?.user?.email ?: email
                val userName = currentSession?.user?.displayName.orEmpty()
                _authStatus.value = AuthStatus.Authenticated(email = userEmail, name = userName)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e.toAppError())
            }
        }
    }

    override suspend fun signUp(email: String, password: String, name: String): Result<Unit> {
        return withContext(dispatchers.io) {
            if (isPlaceholderConfig) {
                _authStatus.value = AuthStatus.Authenticated(email = email, name = name)
                return@withContext Result.success(Unit)
            }
            try {
                auth.signUpWith(Email) {
                    this.email = email
                    this.password = password
                    // Stored as user metadata; the create-profile trigger reads
                    // raw_user_meta_data->>'display_name' to seed profiles.display_name.
                    this.data = buildJsonObject { put("display_name", name) }
                }
                // With email confirmation on, Supabase creates the user but returns no session.
                if (auth.currentSessionOrNull() == null) {
                    return@withContext Result.failure(
                        AppError.Validation("Account created. Confirm your email, then sign in."),
                    )
                }
                _authStatus.value = AuthStatus.Authenticated(email = email, name = name)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e.toAppError())
            }
        }
    }

    override suspend fun signInWithGoogle(): Result<Unit> {
        return withContext(dispatchers.io) {
            if (isPlaceholderConfig) {
                return@withContext Result.failure(
                    AppError.Validation("Google sign-in requires a Supabase backend."),
                )
            }
            try {
                // Opens the system browser for the OAuth flow. The authenticated
                // session is returned via the focusflow://auth deep link and picked
                // up by observeSession(); this call itself only launches the browser.
                auth.signInWith(Google)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e.toAppError())
            }
        }
    }

    override suspend fun changePassword(newPassword: String): Result<Unit> = withContext(dispatchers.io) {
        runCatchingApp {
            if (isPlaceholderConfig) throw AppError.Validation("Changing the password requires a Supabase backend.")
            auth.updateUser { password = newPassword }
            Unit
        }
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> = withContext(dispatchers.io) {
        runCatchingApp {
            if (isPlaceholderConfig) throw AppError.Validation("Resetting the password requires a Supabase backend.")
            auth.resetPasswordForEmail(email)
        }
    }

    private val _passwordRecovery = MutableStateFlow(false)
    override val passwordRecovery: StateFlow<Boolean> = _passwordRecovery.asStateFlow()

    override fun setPasswordRecovery(active: Boolean) {
        _passwordRecovery.value = active
    }

    override suspend fun signOut(): Result<Unit> {
        _passwordRecovery.value = false
        return withContext(dispatchers.io) {
            if (isPlaceholderConfig) {
                _authStatus.value = AuthStatus.Unauthenticated
                return@withContext Result.success(Unit)
            }
            try {
                auth.signOut()
                _authStatus.value = AuthStatus.Unauthenticated
                Result.success(Unit)
            } catch (_: Exception) {
                _authStatus.value = AuthStatus.Unauthenticated
                Result.success(Unit)
            }
        }
    }
}
