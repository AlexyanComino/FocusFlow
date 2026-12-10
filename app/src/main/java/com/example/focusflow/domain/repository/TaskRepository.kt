package com.example.focusflow.domain.repository

import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskInput

interface TaskRepository {
    /** All tasks of the user, or only those of [projectId] when given. */
    suspend fun getTasks(projectId: String? = null): Result<List<Task>>
    suspend fun getTask(id: String): Result<Task>

    /** Fails with a validation error when the title is blank or the estimate is not positive. */
    suspend fun createTask(input: TaskInput): Result<Unit>
    suspend fun updateTask(id: String, input: TaskInput): Result<Unit>
    suspend fun deleteTask(id: String): Result<Unit>

    /** The database maintains `completed_at`. */
    suspend fun setTaskStatus(id: String, status: TaskStatus): Result<Unit>
}
