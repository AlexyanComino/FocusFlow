package com.example.focusflow.data.profile

import com.example.focusflow.core.AppError
import com.example.focusflow.core.DispatcherProvider
import com.example.focusflow.data.remote.runCatchingApp
import com.example.focusflow.domain.model.UserProfile
import com.example.focusflow.domain.repository.ProfileRepository
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class ProfileDto(
    @SerialName("display_name") val displayName: String,
    @SerialName("weekly_goal_minutes") val weeklyGoalMinutes: Int,
)

@Singleton
class ProfileRepositoryImpl @Inject constructor(
    private val auth: Auth,
    private val postgrest: Postgrest,
    private val dispatchers: DispatcherProvider,
) : ProfileRepository {

    private fun userOrThrow() = auth.currentUserOrNull() ?: throw AppError.AuthExpired()

    override suspend fun getProfile(): Result<UserProfile> = withContext(dispatchers.io) {
        runCatchingApp {
            val user = userOrThrow()
            val dto = postgrest.from("profiles")
                .select { filter { eq("id", user.id) } }
                .decodeSingle<ProfileDto>()
            UserProfile(user.email.orEmpty(), dto.displayName, dto.weeklyGoalMinutes)
        }
    }

    override suspend fun updateProfile(displayName: String, weeklyGoalMinutes: Int): Result<Unit> =
        withContext(dispatchers.io) {
            runCatchingApp {
                val user = userOrThrow()
                postgrest.from("profiles").update(
                    ProfileDto(displayName.trim(), weeklyGoalMinutes),
                ) { filter { eq("id", user.id) } }
                Unit
            }
        }
}
