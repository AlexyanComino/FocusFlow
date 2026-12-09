package com.example.focusflow.domain.repository

import com.example.focusflow.domain.PlannedBlock
import com.example.focusflow.domain.model.WorkSession
import java.time.Instant

interface WorkSessionRepository {
    /** Planned sessions starting in [from, to). */
    suspend fun getPlannedSessions(from: Instant, to: Instant): Result<List<WorkSession>>

    /** All sessions of a task, any status, oldest first. */
    suspend fun getSessionsForTask(taskId: String): Result<List<WorkSession>>

    suspend fun planSessions(taskId: String, blocks: List<PlannedBlock>): Result<Unit>
    suspend fun moveSession(id: String, block: PlannedBlock): Result<Unit>
    suspend fun deleteSession(id: String): Result<Unit>

    /** Records time actually worked on a task (a completed session, planned or not). */
    suspend fun recordCompletedSession(taskId: String, startedAt: Instant, minutes: Int): Result<Unit>

    /**
     * Every session of the user, any status.
     * shortcut: unbounded, restrict by date range when the history gets large.
     */
    suspend fun getAllSessions(): Result<List<WorkSession>>
}
