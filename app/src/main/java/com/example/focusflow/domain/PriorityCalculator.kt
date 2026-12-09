package com.example.focusflow.domain

import com.example.focusflow.domain.model.Priority
import com.example.focusflow.domain.model.Task
import java.time.Clock
import java.time.Duration
import javax.inject.Inject

data class PriorityScore(
    /** 0..1, higher means "do it sooner". */
    val score: Double,
    val overdue: Boolean,
    val urgency: Double,
    val importance: Double,
    val pressure: Double,
)

/** See docs/priority-algorithm.md. Deterministic for a given task and [clock]. */
class PriorityCalculator @Inject constructor(private val clock: Clock) {

    fun score(task: Task): PriorityScore {
        val importance = when (task.priority) {
            Priority.LOW -> 0.33
            Priority.MEDIUM -> 0.66
            Priority.HIGH -> 1.0
        }
        val due = task.dueAt
            ?: return PriorityScore(W_IMPORTANCE * importance, false, 0.0, importance, 0.0)

        val hoursLeft = Duration.between(clock.instant(), due).toMillis() / MILLIS_PER_HOUR
        if (hoursLeft <= 0) return PriorityScore(1.0, true, 1.0, importance, 1.0)

        val urgency = 1 - (hoursLeft / URGENCY_WINDOW_HOURS).coerceIn(0.0, 1.0)
        // shortcut: all hours until the deadline count as available (no sleep/calendar), refine with the planner.
        val pressure = (task.estimatedMinutes / 60.0 / hoursLeft).coerceIn(0.0, 1.0)
        val score = W_URGENCY * urgency + W_IMPORTANCE * importance + W_PRESSURE * pressure
        return PriorityScore(score, false, urgency, importance, pressure)
    }

    private companion object {
        const val URGENCY_WINDOW_HOURS = 336.0 // 14 days
        const val MILLIS_PER_HOUR = 3_600_000.0
        const val W_URGENCY = 0.5
        const val W_IMPORTANCE = 0.3
        const val W_PRESSURE = 0.2
    }
}
