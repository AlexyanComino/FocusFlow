package com.example.focusflow.data.task

import com.example.focusflow.core.AppError
import com.example.focusflow.core.DispatcherProvider
import com.example.focusflow.data.remote.runCatchingApp
import com.example.focusflow.domain.model.Priority
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskInput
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

@Serializable
internal data class TaskInsertDto(
    val title: String,
    val notes: String,
    val type: String,
    @SerialName("subject_id") val subjectId: String?,
    @SerialName("project_id") val projectId: String?,
    @SerialName("due_at") val dueAt: String?,
    val priority: String,
    @SerialName("estimated_minutes") val estimatedMinutes: Int,
)

private fun TaskInput.validated(): TaskInput {
    val trimmed = title.trim()
    if (trimmed.isEmpty()) throw AppError.Validation("Title is required.")
    if (trimmed.length > 200) throw AppError.Validation("Title is too long (200 characters max).")
    if (estimatedMinutes <= 0) throw AppError.Validation("The estimate must be greater than 0.")
    return copy(title = trimmed)
}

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

    private val table get() = postgrest.from("tasks")

    override suspend fun getTask(id: String) = withContext(dispatchers.io) {
        runCatchingApp {
            table.select { filter { eq("id", id) } }.decodeSingle<TaskDto>().toDomain()
        }
    }

    override suspend fun createTask(input: TaskInput) = withContext(dispatchers.io) {
        runCatchingApp {
            val v = input.validated()
            table.insert(
                TaskInsertDto(
                    v.title, v.notes, v.type.name.lowercase(), v.subjectId, v.projectId,
                    v.dueAt?.toString(), v.priority.name.lowercase(), v.estimatedMinutes,
                ),
            )
            Unit
        }
    }

    override suspend fun updateTask(id: String, input: TaskInput) = withContext(dispatchers.io) {
        runCatchingApp {
            val v = input.validated()
            // The DSL sends explicit nulls, so subject, project and due date can be cleared.
            table.update({
                set("title", v.title)
                set("notes", v.notes)
                set("type", v.type.name.lowercase())
                set("subject_id", v.subjectId)
                set("project_id", v.projectId)
                set("due_at", v.dueAt?.toString())
                set("priority", v.priority.name.lowercase())
                set("estimated_minutes", v.estimatedMinutes)
            }) { filter { eq("id", id) } }
            Unit
        }
    }

    override suspend fun deleteTask(id: String) = withContext(dispatchers.io) {
        runCatchingApp {
            table.delete { filter { eq("id", id) } }
            Unit
        }
    }

    override suspend fun setTaskStatus(id: String, status: TaskStatus) = withContext(dispatchers.io) {
        runCatchingApp {
            table.update({ set("status", status.name.lowercase()) }) { filter { eq("id", id) } }
            Unit
        }
    }
}
