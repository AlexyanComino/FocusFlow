package com.example.focusflow.domain

import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.WorkSession
import com.example.focusflow.testutil.task
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class StatsCalculatorTest {
    private val now = Instant.parse("2026-01-14T10:00:00Z") // Wednesday
    private fun done(at: String) = WorkSession("s", "a", SessionStatus.COMPLETED, null, null, Instant.parse(at), 30)

    @Test
    fun splitsMinutesIntoTodayWeekAndTotal() {
        val s = computeStats(
            listOf(task("a")),
            listOf(done("2026-01-14T08:00:00Z"), done("2026-01-12T08:00:00Z"), done("2026-01-05T08:00:00Z")),
            600, now, ZoneOffset.UTC,
        )
        assertEquals(30, s.todayMinutes)
        assertEquals(60, s.weekMinutes)
        assertEquals(90, s.totalMinutes)
        assertEquals(listOf(30, 0, 30, 0, 0, 0, 0), s.dailyMinutes)
    }

    @Test
    fun plannedSessionsDoNotCount() {
        val planned = WorkSession("p", "a", SessionStatus.PLANNED, now, 60, null, null)
        assertEquals(0, computeStats(listOf(task("a")), listOf(planned), 600, now, ZoneOffset.UTC).totalMinutes)
    }

    @Test
    fun completionAndGoal() {
        val tasks = listOf(
            task("a", TaskStatus.DONE).copy(completedAt = Instant.parse("2026-01-13T10:00:00Z")),
            task("b", TaskStatus.DONE).copy(completedAt = Instant.parse("2025-12-01T10:00:00Z")),
            task("c"), task("d"),
        )
        val s = computeStats(tasks, listOf(done("2026-01-14T08:00:00Z")), 60, now, ZoneOffset.UTC)
        assertEquals(1, s.completedThisWeek)
        assertEquals(2, s.completedTotal)
        assertEquals(0.5f, s.completionRate, 0f)
        assertEquals(0.5f, s.weekGoalProgress, 0f)
    }

    @Test
    fun emptyDataIsZeroNotNaN() {
        val s = computeStats(emptyList(), emptyList(), 0, now, ZoneOffset.UTC)
        assertEquals(0f, s.completionRate, 0f)
        assertEquals(0f, s.weekGoalProgress, 0f)
    }

    @Test
    fun groupsBySubject() {
        val tasks = listOf(task("a").copy(subjectId = "math"))
        val s = computeStats(tasks, listOf(done("2026-01-14T08:00:00Z")), 600, now, ZoneOffset.UTC)
        assertEquals(mapOf<String?, Int>("math" to 30), s.minutesBySubject)
    }

    @Test
    fun streakCountsConsecutiveDaysEndingTodayOrYesterday() {
        val days = listOf(done("2026-01-14T08:00:00Z"), done("2026-01-13T08:00:00Z"), done("2026-01-11T08:00:00Z"))
        assertEquals(2, workStreakDays(days, now, ZoneOffset.UTC))
        // nothing yet today: yesterday's streak is still alive
        assertEquals(1, workStreakDays(listOf(done("2026-01-13T08:00:00Z")), now, ZoneOffset.UTC))
        // a gap of a full day breaks it
        assertEquals(0, workStreakDays(listOf(done("2026-01-12T08:00:00Z")), now, ZoneOffset.UTC))
        assertEquals(0, workStreakDays(emptyList(), now, ZoneOffset.UTC))
    }
}

class ProjectProgressTest {
    @Test
    fun countsDoneTasksPerProject() {
        val projects = listOf(
            com.example.focusflow.domain.model.Project("p", "P", null, null),
            com.example.focusflow.domain.model.Project("empty", "E", null, null),
        )
        val tasks = listOf(
            task("a", TaskStatus.DONE).copy(projectId = "p"),
            task("b").copy(projectId = "p"),
            task("c"),
        )
        val result = projectProgress(projects, tasks)
        assertEquals(0.5f, result[0].fraction, 0f)
        assertEquals(0f, result[1].fraction, 0f)
    }
}
