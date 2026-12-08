package com.example.focusflow.data.auth

/** Represents the user's authentication state in the app. */
sealed interface AuthStatus {
    data object Loading : AuthStatus
    data class Authenticated(val email: String, val name: String) : AuthStatus
    data object Unauthenticated : AuthStatus
}
