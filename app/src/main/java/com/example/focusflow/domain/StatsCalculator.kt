package com.example.focusflow.domain

import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.WorkSession
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class Stats(
    val todayMinutes: Int,
    val weekMinutes: Int,
    val totalMinutes: Int,
    val completedThisWeek: Int,
    val completedTotal: Int,
    val totalTasks: Int,
    val weeklyGoalMinutes: Int,
    /** Minutes worked per day of the current week, Monday first. */
    val dailyMinutes: List<Int>,
    /** Minutes worked per subject id (null = tasks without subject), all time. */
    val minutesBySubject: Map<String?, Int>,
) {
    /** Share of tasks that are done, 0..1. */
    val completionRate: Float get() = if (totalTasks == 0) 0f else completedTotal / totalTasks.toFloat()

    /** Progress toward the weekly goal, 0..1 (a goal of 0 counts as no goal). */
    val weekGoalProgress: Float
        get() = if (weeklyGoalMinutes <= 0) 0f else (weekMinutes / weeklyGoalMinutes.toFloat()).coerceAtMost(1f)
}

/** Weeks start on Monday and "today" is the day of [now] in [zone]. */
fun computeStats(
    tasks: List<Task>,
    sessions: List<WorkSession>,
    weeklyGoalMinutes: Int,
    now: Instant,
    zone: ZoneId,
): Stats {
    val today = now.atZone(zone).toLocalDate()
    val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val week = weekStart..weekStart.plusDays(6)
    val taskById = tasks.associateBy { it.id }

    val worked = sessions
        .filter { it.status == SessionStatus.COMPLETED && it.startedAt != null }
        .map { it.startedAt!!.atZone(zone).toLocalDate() to (it.actualMinutes ?: 0) to it.taskId }
    fun minutesOn(match: (LocalDate) -> Boolean) = worked.filter { match(it.first.first) }.sumOf { it.first.second }

    val done = tasks.filter { it.status == TaskStatus.DONE }
    return Stats(
        todayMinutes = minutesOn { it == today },
        weekMinutes = minutesOn { it in week },
        totalMinutes = minutesOn { true },
        completedThisWeek = done.count { t -> t.completedAt?.atZone(zone)?.toLocalDate()?.let { it in week } == true },
        completedTotal = done.size,
        totalTasks = tasks.size,
        weeklyGoalMinutes = weeklyGoalMinutes,
        dailyMinutes = List(7) { i -> weekStart.plusDays(i.toLong()).let { d -> minutesOn { it == d } } },
        minutesBySubject = worked.groupBy { taskById[it.second]?.subjectId }
            .mapValues { (_, v) -> v.sumOf { it.first.second } },
    )
}

data class ProjectProgress(val projectId: String, val name: String, val done: Int, val total: Int) {
    val fraction: Float get() = if (total == 0) 0f else done / total.toFloat()
}

fun projectProgress(projects: List<com.example.focusflow.domain.model.Project>, tasks: List<Task>): List<ProjectProgress> =
    projects.map { p ->
        val own = tasks.filter { it.projectId == p.id }
        ProjectProgress(p.id, p.name, own.count { it.status == TaskStatus.DONE }, own.size)
    }

/**
 * Consecutive days, ending today, with at least one completed work session. A day without work
 * yet does not break a streak that reached yesterday.
 */
fun workStreakDays(sessions: List<WorkSession>, now: Instant, zone: ZoneId): Int {
    val days = sessions
        .filter { it.status == SessionStatus.COMPLETED && (it.actualMinutes ?: 0) > 0 }
        .mapNotNull { it.startedAt?.atZone(zone)?.toLocalDate() }
        .toSet()
    var day = now.atZone(zone).toLocalDate().let { if (it in days) it else it.minusDays(1) }
    var streak = 0
    while (day in days) { streak++; day = day.minusDays(1) }
    return streak
}
