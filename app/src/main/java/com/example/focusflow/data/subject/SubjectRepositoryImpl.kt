package com.example.focusflow.data.subject

import com.example.focusflow.core.AppError
import com.example.focusflow.core.DispatcherProvider
import com.example.focusflow.data.remote.runCatchingApp
import com.example.focusflow.domain.model.Subject
import com.example.focusflow.domain.repository.SubjectRepository
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.query.Order
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
internal data class SubjectDto(val id: String, val name: String, val color: String)

@Serializable
internal data class SubjectWriteDto(val name: String, val color: String)

internal fun SubjectDto.toDomain() = Subject(id, name, color)

private val COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

private fun validated(name: String, color: String): SubjectWriteDto {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) throw AppError.Validation("Name is required.")
    if (trimmed.length > 100) throw AppError.Validation("Name is too long (100 characters max).")
    if (!COLOR_REGEX.matches(color)) throw AppError.Validation("Invalid color.")
    return SubjectWriteDto(trimmed, color)
}

@Singleton
class SubjectRepositoryImpl @Inject constructor(
    private val postgrest: Postgrest,
    private val dispatchers: DispatcherProvider,
) : SubjectRepository {

    private val table get() = postgrest.from("subjects")

    override suspend fun getSubjects() = withContext(dispatchers.io) {
        runCatchingApp {
            table.select { order("name", Order.ASCENDING) }
                .decodeList<SubjectDto>().map { it.toDomain() }
        }
    }

    override suspend fun createSubject(name: String, color: String) = withContext(dispatchers.io) {
        runCatchingApp {
            table.insert(validated(name, color)) { select() }
                .decodeSingle<SubjectDto>().toDomain()
        }
    }

    override suspend fun updateSubject(id: String, name: String, color: String) =
        withContext(dispatchers.io) {
            runCatchingApp {
                table.update(validated(name, color)) { filter { eq("id", id) } }
                Unit
            }
        }

    override suspend fun deleteSubject(id: String) = withContext(dispatchers.io) {
        runCatchingApp {
            table.delete { filter { eq("id", id) } }
            Unit
        }
    }
}
