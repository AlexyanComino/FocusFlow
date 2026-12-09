package com.example.focusflow.domain

import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.WorkSession
import java.time.LocalDate
import java.time.ZoneId

enum class CalendarItemKind { DEADLINE, SESSION }

data class CalendarItem(
    val taskId: String,
    val title: String,
    val subjectId: String?,
    val kind: CalendarItemKind,
    val date: LocalDate,
    /** Minutes since local midnight. */
    val startMinute: Int,
    val durationMinutes: Int,
)

const val DEADLINE_DISPLAY_MINUTES = 30

/**
 * Items of the 7 days starting at [weekStart], in [zone]: deadlines of open tasks and planned sessions.
 * shortcut: a session crossing midnight is cut at the end of its first day, split it if that matters.
 */
fun buildWeekItems(
    weekStart: LocalDate,
    tasks: List<Task>,
    sessions: List<WorkSession>,
    zone: ZoneId,
): List<CalendarItem> {
    val days = weekStart..weekStart.plusDays(6)
    val byId = tasks.associateBy { it.id }
    val deadlines = tasks.filter { it.status != TaskStatus.DONE }.mapNotNull { t ->
        val due = t.dueAt?.atZone(zone) ?: return@mapNotNull null
        if (due.toLocalDate() !in days) return@mapNotNull null
        val start = (due.hour * 60 + due.minute).coerceAtMost(MINUTES_PER_DAY - DEADLINE_DISPLAY_MINUTES)
        CalendarItem(t.id, t.title, t.subjectId, CalendarItemKind.DEADLINE, due.toLocalDate(), start, DEADLINE_DISPLAY_MINUTES)
    }
    val planned = sessions.filter { it.status == SessionStatus.PLANNED }.mapNotNull { s ->
        val task = byId[s.taskId] ?: return@mapNotNull null
        val start = s.plannedStart?.atZone(zone) ?: return@mapNotNull null
        if (start.toLocalDate() !in days) return@mapNotNull null
        val startMinute = start.hour * 60 + start.minute
        val duration = (s.plannedMinutes ?: 0).coerceAtMost(MINUTES_PER_DAY - startMinute)
        CalendarItem(task.id, task.title, task.subjectId, CalendarItemKind.SESSION, start.toLocalDate(), startMinute, duration)
    }
    return deadlines + planned
}

private const val MINUTES_PER_DAY = 24 * 60
