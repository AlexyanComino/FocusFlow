package com.example.focusflow.data.session

import com.example.focusflow.core.DispatcherProvider
import com.example.focusflow.data.remote.runCatchingApp
import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.WorkSession
import com.example.focusflow.domain.repository.WorkSessionRepository
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.query.Order
import java.time.Instant
import java.time.OffsetDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class WorkSessionDto(
    val id: String,
    @SerialName("task_id") val taskId: String,
    val status: String,
    @SerialName("planned_start") val plannedStart: String?,
    @SerialName("planned_minutes") val plannedMinutes: Int?,
    @SerialName("started_at") val startedAt: String?,
    @SerialName("actual_minutes") val actualMinutes: Int?,
)

private fun String.toInstant(): Instant = OffsetDateTime.parse(this).toInstant()

internal fun WorkSessionDto.toDomain() = WorkSession(
    id, taskId, SessionStatus.valueOf(status.uppercase()),
    plannedStart?.toInstant(), plannedMinutes, startedAt?.toInstant(), actualMinutes,
)

@Singleton
class WorkSessionRepositoryImpl @Inject constructor(
    private val postgrest: Postgrest,
    private val dispatchers: DispatcherProvider,
) : WorkSessionRepository {

    private val table get() = postgrest.from("work_sessions")

    override suspend fun getPlannedSessions(from: Instant, to: Instant) = withContext(dispatchers.io) {
        runCatchingApp {
            table.select {
                filter {
                    eq("status", "planned")
                    gte("planned_start", from.toString())
                    lt("planned_start", to.toString())
                }
                order("planned_start", Order.ASCENDING)
            }.decodeList<WorkSessionDto>().map { it.toDomain() }
        }
    }
}
