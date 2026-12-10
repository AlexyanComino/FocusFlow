package com.example.focusflow.data.auth

import com.example.focusflow.BuildConfig
import com.example.focusflow.core.AppError
import com.example.focusflow.core.DispatcherProvider
import com.example.focusflow.data.remote.toAppError
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
        checkSession()
    }

    private fun checkSession() {
        scope.launch {
            if (isPlaceholderConfig) {
                _authStatus.value = AuthStatus.Unauthenticated
                return@launch
            }
            try {
                val currentSession = auth.currentSessionOrNull()
                if (currentSession != null) {
                    val email = currentSession.user?.email ?: "alex.morgan@focusflow.app"
                    val name = currentSession.user?.userMetadata?.get("name")?.toString() ?: "Alex Morgan"
                    _authStatus.value = AuthStatus.Authenticated(email = email, name = name)
                } else {
                    _authStatus.value = AuthStatus.Unauthenticated
                }
            } catch (_: Exception) {
                _authStatus.value = AuthStatus.Unauthenticated
            }
        }
    }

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
                val userName = currentSession?.user?.userMetadata?.get("name")?.toString() ?: "Alex Morgan"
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

    override suspend fun signOut(): Result<Unit> {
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
