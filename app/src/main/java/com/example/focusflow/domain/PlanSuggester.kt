package com.example.focusflow.domain

import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.WorkSession
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Proposed sessions for one task. [afterDeadline] is true for overdue tasks, which can only be scheduled late. */
data class TaskSuggestion(
    val task: Task,
    val blocks: List<PlannedBlock>,
    val afterDeadline: Boolean,
    /** Minutes that did not fit before the deadline (or in the horizon). */
    val unplacedMinutes: Int,
)

/**
 * Suggests where to work on overdue and urgent tasks. Rules (v1):
 * - candidates are open tasks that are overdue or score at least [urgentScore], with time left to plan;
 * - large tasks are cut into blocks of at most [maxBlock] minutes, on different days when possible;
 * - blocks go in the earliest free slot of the working window, never overlapping an existing session,
 *   never above [maxDailyMinutes] per day, and never ending after the deadline unless the task is overdue.
 *
 * shortcut: [maxDailyMinutes] is a constant, the profile has no daily workload setting yet.
 */
class PlanSuggester(
    private val maxDailyMinutes: Int = 240,
    private val windowStart: LocalTime = LocalTime.of(9, 0),
    private val windowEnd: LocalTime = LocalTime.of(21, 0),
    private val maxBlock: Int = DEFAULT_BLOCK_MINUTES,
    private val horizonDays: Int = 14,
    private val urgentScore: Double = 0.6,
) {
    fun suggest(
        tasks: List<Task>,
        sessions: List<WorkSession>,
        scores: Map<String, PriorityScore>,
        now: Instant,
        zone: ZoneId,
    ): List<TaskSuggestion> {
        val planned = sessions.filter { it.status == SessionStatus.PLANNED && it.plannedStart != null }
        val busy = planned.map { it.plannedStart!! to it.plannedStart.plusSeconds((it.plannedMinutes ?: 0) * 60L) }.toMutableList()
        val load = HashMap<LocalDate, Int>()
        planned.forEach { load.merge(it.plannedStart!!.atZone(zone).toLocalDate(), it.plannedMinutes ?: 0, Int::plus) }

        val today = now.atZone(zone).toLocalDate()
        val earliest = roundUpTo15(now, zone)

        return tasks
            .filter { it.status != TaskStatus.DONE }
            .mapNotNull { t -> scores[t.id]?.takeIf { it.overdue || it.score >= urgentScore }?.let { t to it } }
            .sortedByDescending { (_, s) -> s.score }
            .mapNotNull { (task, score) ->
                val remaining = remainingUnplannedMinutes(task, sessions.filter { it.taskId == task.id }, now)
                if (remaining <= 0) return@mapNotNull null
                val lastDay = if (score.overdue || task.dueAt == null) today.plusDays(horizonDays - 1L)
                else minOf(task.dueAt.atZone(zone).toLocalDate(), today.plusDays(horizonDays - 1L))
                val days = generateSequence(today) { it.plusDays(1) }.takeWhile { !it.isAfter(lastDay) }.toList()
                val deadline = task.dueAt.takeUnless { score.overdue }

                val blocks = mutableListOf<PlannedBlock>()
                val usedDays = HashSet<LocalDate>()
                for (size in splitEstimate(remaining, maxBlock)) {
                    // Prefer a day this task is not already planned on, then any day.
                    val found = (days.filter { it !in usedDays } + days.filter { it in usedDays }).firstNotNullOfOrNull { day ->
                        if ((load[day] ?: 0) + size > maxDailyMinutes) null
                        else findSlot(day, size, earliest, deadline, busy, zone)?.let { day to it }
                    } ?: continue
                    val (day, start) = found
                    blocks += PlannedBlock(start, size)
                    busy += start to start.plusSeconds(size * 60L)
                    load.merge(day, size, Int::plus)
                    usedDays += day
                }
                if (blocks.isEmpty()) null
                else TaskSuggestion(task, blocks.sortedBy { it.start }, score.overdue, remaining - blocks.sumOf { it.minutes })
            }
    }

    private fun findSlot(
        day: LocalDate,
        minutes: Int,
        earliest: Instant,
        deadline: Instant?,
        busy: List<Pair<Instant, Instant>>,
        zone: ZoneId,
    ): Instant? {
        val limit = day.atTime(windowEnd).atZone(zone).toInstant()
        var start = maxOf(day.atTime(windowStart).atZone(zone).toInstant(), earliest)
        while (true) {
            val end = start.plus(Duration.ofMinutes(minutes.toLong()))
            if (end.isAfter(limit)) return null
            if (deadline != null && end.isAfter(deadline)) return null
            if (busy.none { (s, e) -> start < e && s < end }) return start
            start = start.plus(Duration.ofMinutes(15))
        }
    }

    private fun roundUpTo15(now: Instant, zone: ZoneId): Instant {
        var t = now.truncatedTo(ChronoUnit.MINUTES)
        if (t.isBefore(now)) t = t.plus(Duration.ofMinutes(1))
        val minute = t.atZone(zone).minute
        return t.plus(Duration.ofMinutes(((15 - minute % 15) % 15).toLong()))
    }
}
