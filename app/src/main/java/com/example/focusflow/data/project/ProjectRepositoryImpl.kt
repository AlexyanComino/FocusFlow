package com.example.focusflow.data.project

import com.example.focusflow.core.AppError
import com.example.focusflow.core.DispatcherProvider
import com.example.focusflow.data.remote.runCatchingApp
import com.example.focusflow.domain.model.Project
import com.example.focusflow.domain.repository.ProjectRepository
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
internal data class ProjectDto(
    val id: String,
    val name: String,
    @SerialName("subject_id") val subjectId: String?,
    @SerialName("due_at") val dueAt: String?,
)

@Serializable
internal data class ProjectInsertDto(
    val name: String,
    @SerialName("subject_id") val subjectId: String?,
    @SerialName("due_at") val dueAt: String?,
)

internal fun ProjectDto.toDomain() =
    Project(id, name, subjectId, dueAt?.let { OffsetDateTime.parse(it).toInstant() })

private fun validName(name: String): String {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) throw AppError.Validation("Name is required.")
    if (trimmed.length > 150) throw AppError.Validation("Name is too long (150 characters max).")
    return trimmed
}

@Singleton
class ProjectRepositoryImpl @Inject constructor(
    private val postgrest: Postgrest,
    private val dispatchers: DispatcherProvider,
) : ProjectRepository {

    private val table get() = postgrest.from("projects")

    override suspend fun getProjects() = withContext(dispatchers.io) {
        runCatchingApp {
            table.select { order("name", Order.ASCENDING) }
                .decodeList<ProjectDto>().map { it.toDomain() }
        }
    }

    override suspend fun getProject(id: String) = withContext(dispatchers.io) {
        runCatchingApp {
            table.select { filter { eq("id", id) } }.decodeSingle<ProjectDto>().toDomain()
        }
    }

    override suspend fun createProject(name: String, subjectId: String?, dueAt: Instant?) =
        withContext(dispatchers.io) {
            runCatchingApp {
                table.insert(ProjectInsertDto(validName(name), subjectId, dueAt?.toString()))
                Unit
            }
        }

    override suspend fun updateProject(id: String, name: String, subjectId: String?, dueAt: Instant?) =
        withContext(dispatchers.io) {
            runCatchingApp {
                val validated = validName(name)
                // The DSL sends explicit nulls, so a subject or due date can be cleared.
                table.update({
                    set("name", validated)
                    set("subject_id", subjectId)
                    set("due_at", dueAt?.toString())
                }) { filter { eq("id", id) } }
                Unit
            }
        }

    override suspend fun deleteProject(id: String) = withContext(dispatchers.io) {
        runCatchingApp {
            table.delete { filter { eq("id", id) } }
            Unit
        }
    }
}
