package com.example.focusflow.domain.repository

import com.example.focusflow.domain.model.Task

interface TaskRepository {
    /** All tasks of the user, or only those of [projectId] when given. */
    suspend fun getTasks(projectId: String? = null): Result<List<Task>>
}
