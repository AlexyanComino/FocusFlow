package com.example.focusflow.domain

import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.WorkSession
import com.example.focusflow.testutil.task
import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RemindersTest {
    private val now = Instant.parse("2026-01-12T08:00:00Z")

    @Test
    fun deadlineReminderIsTwoHoursBefore() {
        val t = task("a").copy(dueAt = now.plus(Duration.ofHours(10)))
        val r = buildReminders(listOf(t), emptyList(), now).single()
        assertEquals(now.plus(Duration.ofHours(8)), r.at)
        assertEquals(ReminderKind.DEADLINE, r.kind)
    }

    @Test
    fun skipsPastDoneAndFarAwayItems() {
        val tasks = listOf(
            task("soon").copy(dueAt = now.plus(Duration.ofHours(1))), // reminder time already passed
            task("done", TaskStatus.DONE).copy(dueAt = now.plus(Duration.ofHours(10))),
            task("far").copy(dueAt = now.plus(Duration.ofDays(30))),
            task("none"),
        )
        assertTrue(buildReminders(tasks, emptyList(), now).isEmpty())
    }

    @Test
    fun plannedSessionReminderTenMinutesBefore() {
        val s = WorkSession("s", "a", SessionStatus.PLANNED, now.plus(Duration.ofHours(3)), 60, null, null)
        val r = buildReminders(listOf(task("a")), listOf(s), now).single()
        assertEquals(now.plus(Duration.ofHours(3)).minus(Duration.ofMinutes(10)), r.at)
        assertEquals(ReminderKind.SESSION, r.kind)
    }

    @Test
    fun changingTheDueDateChangesTheKey() {
        val a = buildReminders(listOf(task("a").copy(dueAt = now.plus(Duration.ofHours(10)))), emptyList(), now).single()
        val b = buildReminders(listOf(task("a").copy(dueAt = now.plus(Duration.ofHours(12)))), emptyList(), now).single()
        assertTrue(a.key != b.key)
    }
}
