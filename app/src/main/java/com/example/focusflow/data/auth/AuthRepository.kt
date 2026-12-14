package com.example.focusflow.data.auth

import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val authStatus: StateFlow<AuthStatus>

    suspend fun signIn(email: String, password: String): Result<Unit>
    suspend fun signUp(email: String, password: String, name: String): Result<Unit>
    suspend fun signInWithGoogle(): Result<Unit>
    suspend fun changePassword(newPassword: String): Result<Unit>
    /** Emails a link that reopens the app to choose a new password. */
    suspend fun sendPasswordReset(email: String): Result<Unit>
    /** True from opening such a link until the new password is saved or given up. */
    val passwordRecovery: StateFlow<Boolean>
    fun setPasswordRecovery(active: Boolean)
    suspend fun signOut(): Result<Unit>
}
