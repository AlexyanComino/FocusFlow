package com.example.focusflow.data.auth

import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val authStatus: StateFlow<AuthStatus>

    suspend fun signIn(email: String, password: String): Result<Unit>
    suspend fun signUp(email: String, password: String, name: String): Result<Unit>
    suspend fun signInWithGoogle(): Result<Unit>
    suspend fun changePassword(newPassword: String): Result<Unit>
    suspend fun signOut(): Result<Unit>
}
