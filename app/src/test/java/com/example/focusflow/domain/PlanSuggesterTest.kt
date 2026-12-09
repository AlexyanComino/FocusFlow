package com.example.focusflow.domain

import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.WorkSession
import com.example.focusflow.testutil.task
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanSuggesterTest {
    private val zone = ZoneOffset.UTC
    private val now = Instant.parse("2026-01-12T08:00:00Z") // Monday 08:00
    private val suggester = PlanSuggester()

    private fun urgent(overdue: Boolean = false) = PriorityScore(0.9, overdue, 0.9, 1.0, 0.5)

    private fun suggest(
        tasks: List<com.example.focusflow.domain.model.Task>,
        sessions: List<WorkSession> = emptyList(),
        overdue: Boolean = false,
    ) = suggester.suggest(tasks, sessions, tasks.associate { it.id to urgent(overdue) }, now, zone)

    private fun planned(start: String, minutes: Int, taskId: String = "other") =
        WorkSession("s$start", taskId, SessionStatus.PLANNED, Instant.parse(start), minutes, null, null)

    @Test
    fun placesBlockInEarliestFreeSlotAfterNow() {
        val t = task("a").copy(estimatedMinutes = 60, dueAt = now.plus(Duration.ofDays(3)))
        val s = suggest(listOf(t)).single()
        assertEquals(Instant.parse("2026-01-12T09:00:00Z"), s.blocks.single().start)
        assertFalse(s.afterDeadline)
    }

    @Test
    fun avoidsExistingSessions() {
        val t = task("a").copy(estimatedMinutes = 60, dueAt = now.plus(Duration.ofDays(3)))
        val s = suggest(listOf(t), listOf(planned("2026-01-12T09:00:00Z", 90))).single()
        assertEquals(Instant.parse("2026-01-12T10:30:00Z"), s.blocks.single().start)
    }

    @Test
    fun neverEndsAfterDeadline() {
        val t = task("a").copy(estimatedMinutes = 60, dueAt = Instant.parse("2026-01-12T09:30:00Z"))
        // Only 30 minutes available before the deadline: nothing fits
        assertTrue(suggest(listOf(t)).isEmpty())
    }

    @Test
    fun splitsLargeTaskAcrossDays() {
        val t = task("a").copy(estimatedMinutes = 180, dueAt = now.plus(Duration.ofDays(5)))
        val blocks = suggest(listOf(t)).single().blocks
        assertEquals(listOf(90, 90), blocks.map { it.minutes })
        assertEquals(2, blocks.map { it.start.atZone(zone).toLocalDate() }.distinct().size)
    }

    @Test
    fun respectsDailyLimit() {
        val t = task("a").copy(estimatedMinutes = 60, dueAt = now.plus(Duration.ofDays(3)))
        // Monday already has 240 minutes planned
        val s = suggest(listOf(t), listOf(planned("2026-01-12T14:00:00Z", 240))).single()
        assertEquals(13, s.blocks.single().start.atZone(zone).dayOfMonth)
    }

    @Test
    fun overdueTaskIsScheduledSoonAndFlagged() {
        val t = task("a").copy(estimatedMinutes = 60, dueAt = now.minus(Duration.ofDays(1)))
        val s = suggest(listOf(t), overdue = true).single()
        assertTrue(s.afterDeadline)
        assertEquals(Instant.parse("2026-01-12T09:00:00Z"), s.blocks.single().start)
    }

    @Test
    fun alreadyPlannedTaskIsSkipped() {
        val t = task("a").copy(estimatedMinutes = 60, dueAt = now.plus(Duration.ofDays(3)))
        assertTrue(suggest(listOf(t), listOf(planned("2026-01-13T09:00:00Z", 60, "a"))).isEmpty())
    }
}
