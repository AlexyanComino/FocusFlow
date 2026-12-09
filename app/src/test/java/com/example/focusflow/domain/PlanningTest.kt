package com.example.focusflow.domain

import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.WorkSession
import com.example.focusflow.testutil.task
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanningTest {
    @Test
    fun splitsEvenly() {
        assertEquals(listOf(90, 90), splitEstimate(180))
        assertEquals(listOf(67, 67, 66), splitEstimate(200))
        assertEquals(listOf(45), splitEstimate(45))
    }

    @Test
    fun splitHandlesInvalidInput() {
        assertEquals(emptyList<Int>(), splitEstimate(0))
        assertEquals(emptyList<Int>(), splitEstimate(60, 0))
    }

    @Test
    fun remainingSubtractsPlannedAndCompletedOnly() {
        val sessions = listOf(
            WorkSession("1", "t", SessionStatus.PLANNED, Instant.EPOCH, 30, null, null),
            WorkSession("2", "t", SessionStatus.COMPLETED, null, null, Instant.EPOCH, 20),
            WorkSession("3", "t", SessionStatus.SKIPPED, Instant.EPOCH, 60, null, null),
        )
        assertEquals(10, remainingUnplannedMinutes(task("t").copy(estimatedMinutes = 60), sessions))
        assertEquals(0, remainingUnplannedMinutes(task("t").copy(estimatedMinutes = 40), sessions))
    }

    @Test
    fun deadlineWarning() {
        val due = Instant.parse("2026-01-10T12:00:00Z")
        val t = task("t").copy(dueAt = due)
        assertTrue(t.endsAfterDeadline(PlannedBlock(due.minusSeconds(1800), 60)))
        assertFalse(t.endsAfterDeadline(PlannedBlock(due.minusSeconds(3600), 60)))
        assertFalse(task("t").endsAfterDeadline(PlannedBlock(due, 60)))
    }
}
