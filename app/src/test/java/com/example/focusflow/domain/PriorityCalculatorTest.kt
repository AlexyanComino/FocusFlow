package com.example.focusflow.domain

import com.example.focusflow.domain.model.Priority
import com.example.focusflow.domain.model.Task
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.TaskType
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PriorityCalculatorTest {
    private val now = Instant.parse("2026-01-10T12:00:00Z")
    private val calc = PriorityCalculator(Clock.fixed(now, ZoneOffset.UTC))

    private fun task(dueHours: Long?, priority: Priority = Priority.MEDIUM, minutes: Int = 60) = Task(
        "id", "t", "", TaskType.ASSIGNMENT, null, null, dueHours?.let { now.plus(Duration.ofHours(it)) },
        priority, minutes, TaskStatus.TODO, null,
    )

    @Test
    fun overdueGetsMaxScoreAndFlag() {
        val s = calc.score(task(-5))
        assertEquals(1.0, s.score, 0.0)
        assertTrue(s.overdue)
    }

    @Test
    fun matchesFormula() {
        // 24h left, 2h estimate, high priority
        val s = calc.score(task(24, Priority.HIGH, 120))
        val urgency = 1 - 24 / 336.0
        val pressure = 2 / 24.0
        assertEquals(0.5 * urgency + 0.3 * 1.0 + 0.2 * pressure, s.score, 1e-9)
        assertFalse(s.overdue)
    }

    @Test
    fun noDueDateOnlyUsesImportance() {
        assertEquals(0.3 * 0.66, calc.score(task(null)).score, 1e-9)
    }

    @Test
    fun soonerDeadlineRanksHigher() {
        assertTrue(calc.score(task(10)).score > calc.score(task(200)).score)
    }

    @Test
    fun sameInputSameScore() {
        assertEquals(calc.score(task(30)), calc.score(task(30)))
    }
}

class PriorityCalculatorEdgeCasesTest {
    private val now = Instant.parse("2026-03-28T12:00:00Z")
    private fun calc(zone: ZoneOffset = ZoneOffset.UTC) = PriorityCalculator(Clock.fixed(now, zone))

    private fun task(due: Instant?, minutes: Int = 60, status: TaskStatus = TaskStatus.TODO) = Task(
        "id", "t", "", TaskType.ASSIGNMENT, null, null, due, Priority.MEDIUM, minutes, status, null,
    )

    @Test
    fun deadlineRightNowIsOverdue() {
        val s = calc().score(task(now))
        assertTrue(s.overdue)
        assertEquals(1.0, s.score, 0.0)
    }

    @Test
    fun deadlineOneSecondAwayIsNotOverdue() {
        assertFalse(calc().score(task(now.plusSeconds(1))).overdue)
    }

    @Test
    fun deadlineInThePastIsOverdue() {
        assertTrue(calc().score(task(now.minus(Duration.ofDays(30)))).overdue)
    }

    @Test
    fun zeroEstimateHasNoPressureAndNoNaN() {
        val s = calc().score(task(now.plus(Duration.ofHours(10)), minutes = 0))
        assertEquals(0.0, s.pressure, 0.0)
        assertFalse(s.score.isNaN())
    }

    @Test
    fun hugeEstimateIsCappedAtFullPressure() {
        val s = calc().score(task(now.plus(Duration.ofHours(2)), minutes = 100_000))
        assertEquals(1.0, s.pressure, 0.0)
        assertTrue(s.score <= 1.0)
    }

    @Test
    fun farDeadlineHasNoUrgency() {
        assertEquals(0.0, calc().score(task(now.plus(Duration.ofDays(60)))).urgency, 0.0)
    }

    @Test
    fun scoreIsIndependentOfTimeZoneAndDst() {
        // 2026-03-29 01:00Z is when Europe/Paris switches to summer time; scores use absolute time.
        val due = Instant.parse("2026-03-29T12:00:00Z")
        assertEquals(calc(ZoneOffset.UTC).score(task(due)), calc(ZoneOffset.ofHours(2)).score(task(due)))
    }

    @Test
    fun scoreStaysWithinZeroAndOne() {
        listOf(null, now.plusSeconds(1), now.plus(Duration.ofDays(3)), now.minusSeconds(5)).forEach {
            val s = calc().score(task(it, minutes = 500)).score
            assertTrue(s in 0.0..1.0)
        }
    }
}
