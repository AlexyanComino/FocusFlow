package com.example.focusflow.domain.repository

import com.example.focusflow.domain.model.Project
import java.time.Instant

interface ProjectRepository {
    suspend fun getProjects(): Result<List<Project>>
    suspend fun getProject(id: String): Result<Project>
    suspend fun createProject(name: String, subjectId: String?, dueAt: Instant?): Result<Unit>
    suspend fun updateProject(id: String, name: String, subjectId: String?, dueAt: Instant?): Result<Unit>

    /** Its tasks are kept and become unassigned. */
    suspend fun deleteProject(id: String): Result<Unit>
}
