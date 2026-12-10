package com.example.focusflow.domain.model

import java.io.Serializable
import java.time.Instant

enum class SessionStatus { PLANNED, COMPLETED, SKIPPED }

/** A planned block (plannedStart + plannedMinutes) or a recorded one (startedAt + actualMinutes). */
data class WorkSession(
    val id: String,
    val taskId: String,
    val status: SessionStatus,
    val plannedStart: Instant?,
    val plannedMinutes: Int?,
    val startedAt: Instant?,
    val actualMinutes: Int?,
) : Serializable
