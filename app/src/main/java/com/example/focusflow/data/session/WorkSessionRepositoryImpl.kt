package com.example.focusflow.data.session

import com.example.focusflow.core.AppError
import com.example.focusflow.core.DispatcherProvider
import com.example.focusflow.domain.PlannedBlock
import com.example.focusflow.data.remote.fetchAll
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

@Serializable
internal data class PlannedSessionInsertDto(
    @SerialName("task_id") val taskId: String,
    val status: String,
    @SerialName("planned_start") val plannedStart: String,
    @SerialName("planned_minutes") val plannedMinutes: Int,
)

@Serializable
internal data class CompletedSessionInsertDto(
    @SerialName("task_id") val taskId: String,
    val status: String,
    @SerialName("started_at") val startedAt: String,
    @SerialName("actual_minutes") val actualMinutes: Int,
)

private fun PlannedBlock.validated(): PlannedBlock {
    if (minutes <= 0) throw AppError.Validation("A session must last more than 0 minutes.")
    return this
}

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

    override suspend fun getSessionsForTask(taskId: String) = withContext(dispatchers.io) {
        runCatchingApp {
            table.select {
                filter { eq("task_id", taskId) }
                order("created_at", Order.ASCENDING)
            }.decodeList<WorkSessionDto>().map { it.toDomain() }
        }
    }

    override suspend fun planSessions(taskId: String, blocks: List<PlannedBlock>) = withContext(dispatchers.io) {
        runCatchingApp {
            if (blocks.isEmpty()) throw AppError.Validation("Nothing to plan.")
            table.insert(
                blocks.map { it.validated() }.map {
                    PlannedSessionInsertDto(taskId, "planned", it.start.toString(), it.minutes)
                },
            )
            Unit
        }
    }

    override suspend fun moveSession(id: String, block: PlannedBlock) = withContext(dispatchers.io) {
        runCatchingApp {
            val b = block.validated()
            table.update({
                set("planned_start", b.start.toString())
                set("planned_minutes", b.minutes)
            }) { filter { eq("id", id) } }
            Unit
        }
    }

    override suspend fun deleteSession(id: String) = withContext(dispatchers.io) {
        runCatchingApp {
            table.delete { filter { eq("id", id) } }
            Unit
        }
    }

    override suspend fun recordCompletedSession(taskId: String, startedAt: Instant, minutes: Int) =
        withContext(dispatchers.io) {
            runCatchingApp {
                if (minutes <= 0) throw AppError.Validation("Nothing to record.")
                table.insert(CompletedSessionInsertDto(taskId, "completed", startedAt.toString(), minutes))
                Unit
            }
        }

    override suspend fun getAllSessions() = withContext(dispatchers.io) {
        runCatchingApp {
            fetchAll { first, last ->
                table.select {
                    // The id breaks ties, so that no row moves between two pages.
                    order("created_at", Order.ASCENDING)
                    order("id", Order.ASCENDING)
                    range(first, last)
                }.decodeList<WorkSessionDto>()
            }.map { it.toDomain() }
        }
    }
}
