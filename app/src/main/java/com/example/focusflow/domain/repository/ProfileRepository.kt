package com.example.focusflow.domain.repository

import com.example.focusflow.domain.model.UserProfile

interface ProfileRepository {
    suspend fun getProfile(): Result<UserProfile>
    suspend fun updateProfile(displayName: String, weeklyGoalMinutes: Int): Result<Unit>
}
