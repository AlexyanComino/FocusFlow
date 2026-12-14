package com.example.focusflow.domain

import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.WorkSession
import java.time.Instant

const val DEFAULT_BLOCK_MINUTES = 90

/** A session to create: starts at [start] and lasts [minutes]. */
data class PlannedBlock(val start: Instant, val minutes: Int)

/** Splits [totalMinutes] into the fewest blocks of at most [maxBlock], as even as possible (180 -> 90, 90; 200 -> 67, 67, 66). */
fun splitEstimate(totalMinutes: Int, maxBlock: Int = DEFAULT_BLOCK_MINUTES): List<Int> {
    if (totalMinutes <= 0 || maxBlock <= 0) return emptyList()
    val count = (totalMinutes + maxBlock - 1) / maxBlock
    val base = totalMinutes / count
    val extra = totalMinutes % count
    return List(count) { if (it < extra) base + 1 else base }
}

/**
 * Estimate minus what is done or still planned, never below 0. A planned session that is over was
 * either recorded as completed work or missed, so it no longer counts.
 */
fun remainingUnplannedMinutes(task: Task, sessions: List<WorkSession>, now: Instant): Int {
    val used = sessions.sumOf {
        when (it.status) {
            SessionStatus.PLANNED -> {
                val minutes = it.plannedMinutes ?: 0
                if (it.plannedStart?.plusSeconds(minutes * 60L)?.isAfter(now) == true) minutes else 0
            }
            SessionStatus.COMPLETED -> it.actualMinutes ?: 0
            SessionStatus.SKIPPED -> 0
        }
    }
    return (task.estimatedMinutes - used).coerceAtLeast(0)
}

/** True when the block ends after the task's due date. */
fun Task.endsAfterDeadline(block: PlannedBlock): Boolean =
    dueAt != null && block.start.plusSeconds(block.minutes * 60L).isAfter(dueAt)
