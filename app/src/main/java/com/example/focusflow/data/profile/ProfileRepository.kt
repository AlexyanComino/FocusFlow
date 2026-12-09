package com.example.focusflow.data.profile

data class UserProfile(val email: String, val displayName: String, val weeklyGoalMinutes: Int)

interface ProfileRepository {
    suspend fun getProfile(): Result<UserProfile>
    suspend fun updateProfile(displayName: String, weeklyGoalMinutes: Int): Result<Unit>
}
