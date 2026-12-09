package com.example.focusflow.data.task

import com.example.focusflow.core.DispatcherProvider
import com.example.focusflow.data.remote.runCatchingApp
import com.example.focusflow.domain.model.Priority
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.TaskType
import com.example.focusflow.domain.repository.TaskRepository
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.query.Order
import java.time.OffsetDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class TaskDto(
    val id: String,
    val title: String,
    val notes: String,
    val type: String,
    @SerialName("subject_id") val subjectId: String?,
    @SerialName("project_id") val projectId: String?,
    @SerialName("due_at") val dueAt: String?,
    val priority: String,
    @SerialName("estimated_minutes") val estimatedMinutes: Int,
    val status: String,
    @SerialName("completed_at") val completedAt: String?,
)

internal fun TaskDto.toDomain() = Task(
    id = id,
    title = title,
    notes = notes,
    type = TaskType.valueOf(type.uppercase()),
    subjectId = subjectId,
    projectId = projectId,
    dueAt = dueAt?.let { OffsetDateTime.parse(it).toInstant() },
    priority = Priority.valueOf(priority.uppercase()),
    estimatedMinutes = estimatedMinutes,
    status = TaskStatus.valueOf(status.uppercase()),
    completedAt = completedAt?.let { OffsetDateTime.parse(it).toInstant() },
)

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val postgrest: Postgrest,
    private val dispatchers: DispatcherProvider,
) : TaskRepository {

    override suspend fun getTasks(projectId: String?) = withContext(dispatchers.io) {
        runCatchingApp {
            postgrest.from("tasks").select {
                filter { if (projectId != null) eq("project_id", projectId) }
                order("due_at", Order.ASCENDING, nullsFirst = false)
            }.decodeList<TaskDto>().map { it.toDomain() }
        }
    }
}
