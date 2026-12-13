package com.example.focusflow.domain

import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.WorkSession
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MIN_TASKS = 3
private const val MAX_ESTIMATE = 99_999 // the estimate field takes 5 digits

/** Estimated and tracked minutes of the usable tasks of one subject. */
data class EstimateAccuracy(val estimatedMinutes: Int, val trackedMinutes: Int) {
    /** Above 1, the work takes longer than estimated. */
    val factor: Double get() = trackedMinutes / estimatedMinutes.toDouble()

    /**
     * [minutes] scaled by the factor and rounded to 5, or null when there is nothing worth
     * suggesting: factor within 15% of 1, or a result equal to [minutes].
     */
    fun correct(minutes: Int): Int? {
        // Integer maths: 0.85 and 1.15 must both count as "within 15%".
        if (minutes <= 0 || abs(trackedMinutes - estimatedMinutes) * 100L <= estimatedMinutes * 15L) return null
        return ((minutes * factor / 5).roundToInt() * 5).coerceIn(5, MAX_ESTIMATE).takeIf { it != minutes }
    }
}

/**
 * Per subject id, over done tasks. A task with less than 25% of its estimate tracked was most likely
 * worked without the timer and is ignored. A subject needs [MIN_TASKS] usable tasks.
 */
fun estimateAccuracy(tasks: List<Task>, sessions: List<WorkSession>): Map<String, EstimateAccuracy> {
    val tracked = sessions.filter { it.status == SessionStatus.COMPLETED }
        .groupBy { it.taskId }
        .mapValues { (_, own) -> own.sumOf { it.actualMinutes ?: 0 } }
    return tasks
        .filter { it.status == TaskStatus.DONE && it.subjectId != null }
        .filter { (tracked[it.id] ?: 0) * 4 >= it.estimatedMinutes }
        .groupBy { it.subjectId!! }
        .filterValues { it.size >= MIN_TASKS }
        .mapValues { (_, own) ->
            EstimateAccuracy(own.sumOf { it.estimatedMinutes }, own.sumOf { tracked.getValue(it.id) })
        }
}
