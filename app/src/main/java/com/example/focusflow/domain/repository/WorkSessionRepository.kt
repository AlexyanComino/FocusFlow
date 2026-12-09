package com.example.focusflow.domain.repository

import com.example.focusflow.domain.model.WorkSession
import java.time.Instant

interface WorkSessionRepository {
    /** Planned sessions starting in [from, to). */
    suspend fun getPlannedSessions(from: Instant, to: Instant): Result<List<WorkSession>>
}
