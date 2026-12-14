package com.example.focusflow.domain

import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.WorkSession
import com.example.focusflow.domain.repository.TaskRepository
import com.example.focusflow.domain.repository.WorkSessionRepository
import java.time.Duration
import java.time.Instant

enum class ReminderKind { DEADLINE, SESSION }

/** [key] is stable for the same item and moment, so a change in the task yields a different reminder. */
data class Reminder(val key: String, val at: Instant, val taskTitle: String, val kind: ReminderKind)

val DEADLINE_LEAD: Duration = Duration.ofHours(2)
val SESSION_LEAD: Duration = Duration.ofMinutes(10)
val REMINDER_HORIZON: Duration = Duration.ofDays(7)

/** Upcoming reminders within [REMINDER_HORIZON]: before open-task deadlines and planned sessions. */
fun buildReminders(tasks: List<Task>, sessions: List<WorkSession>, now: Instant): List<Reminder> {
    val limit = now.plus(REMINDER_HORIZON)
    val byId = tasks.associateBy { it.id }
    val deadlines = tasks.filter { it.status != TaskStatus.DONE }.mapNotNull { t ->
        val at = t.dueAt?.minus(DEADLINE_LEAD) ?: return@mapNotNull null
        Reminder("d:${t.id}:$at", at, t.title, ReminderKind.DEADLINE).takeIf { at.isAfter(now) && at.isBefore(limit) }
    }
    val planned = sessions.filter { it.status == SessionStatus.PLANNED }.mapNotNull { s ->
        val task = byId[s.taskId]?.takeIf { it.status != TaskStatus.DONE } ?: return@mapNotNull null
        val at = s.plannedStart?.minus(SESSION_LEAD) ?: return@mapNotNull null
        Reminder("s:${s.id}:$at", at, task.title, ReminderKind.SESSION).takeIf { at.isAfter(now) && at.isBefore(limit) }
    }
    return (deadlines + planned).sortedBy { it.at }
}

/** Schedules local notifications. Each call replaces everything scheduled before. */
interface ReminderScheduler {
    val enabled: Boolean
    fun setEnabled(enabled: Boolean)
    fun schedule(reminders: List<Reminder>)
}

/** Schedules again from the current data. Changes nothing if it cannot be read. */
suspend fun ReminderScheduler.refresh(tasks: TaskRepository, sessions: WorkSessionRepository, now: Instant) {
    val allTasks = tasks.getTasks().getOrNull() ?: return
    val allSessions = sessions.getAllSessions().getOrNull() ?: return
    schedule(buildReminders(allTasks, allSessions, now))
}
