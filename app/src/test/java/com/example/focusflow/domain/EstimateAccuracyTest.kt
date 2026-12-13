package com.example.focusflow.domain

import com.example.focusflow.domain.model.SessionStatus
import com.example.focusflow.domain.model.TaskStatus
import com.example.focusflow.domain.model.WorkSession
import com.example.focusflow.testutil.task
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EstimateAccuracyTest {
    private fun done(id: String, subject: String? = "math") = task(id, TaskStatus.DONE).copy(subjectId = subject)

    private fun worked(taskId: String, minutes: Int, status: SessionStatus = SessionStatus.COMPLETED) =
        WorkSession("$taskId-$minutes-$status", taskId, status, null, null, Instant.EPOCH, minutes)

    private val tasks = listOf(done("a"), done("b"), done("c"))
    private val sessions = listOf(worked("a", 90), worked("b", 90), worked("c", 50), worked("c", 40))

    private fun factor(t: List<com.example.focusflow.domain.model.Task>, s: List<WorkSession>) =
        estimateAccuracy(t, s)["math"]?.factor

    @Test
    fun factorIsTrackedOverEstimated() = assertEquals(1.5, factor(tasks, sessions)!!, 0.001)

    @Test
    fun openUntimedAndNotCompletedSessionsDoNotChangeTheFactor() {
        val others = tasks + task("open").copy(subjectId = "math") + done("untimed")
        val extra = sessions + worked("open", 500) +
            worked("a", 500, SessionStatus.PLANNED) + worked("b", 500, SessionStatus.SKIPPED)
        assertEquals(1.5, factor(others, extra)!!, 0.001)
    }

    @Test
    fun tasksTrackedUnderAQuarterOfTheEstimateAreIgnored() {
        assertEquals(1.5, factor(tasks + done("d"), sessions + worked("d", 14))!!, 0.001)
        assertEquals((270 + 15) / 240.0, factor(tasks + done("d"), sessions + worked("d", 15))!!, 0.001)
    }

    @Test
    fun noFactorUnderThreeUsableTasks() = assertNull(factor(tasks.take(2), sessions))

    @Test
    fun subjectsAreSeparateAndTasksWithoutSubjectAreSkipped() {
        val none = tasks.map { it.copy(subjectId = null) }
        assertEquals(emptyMap<String, EstimateAccuracy>(), estimateAccuracy(none, sessions))
    }

    @Test
    fun correctedEstimateIsRoundedToFiveMinutes() {
        assertEquals(85, EstimateAccuracy(100, 140).correct(60))
        assertEquals(30, EstimateAccuracy(100, 50).correct(60))
        assertEquals(5, EstimateAccuracy(100, 25).correct(5 + 5))
    }

    @Test
    fun noCorrectionWithinFifteenPercent() {
        assertNull(EstimateAccuracy(100, 115).correct(60))
        assertNull(EstimateAccuracy(100, 85).correct(60))
        assertEquals(70, EstimateAccuracy(100, 116).correct(60))
        assertEquals(50, EstimateAccuracy(100, 84).correct(60))
    }

    @Test
    fun noCorrectionWhenItWouldNotChangeTheEstimate() {
        assertNull(EstimateAccuracy(100, 120).correct(10))
        assertNull(EstimateAccuracy(100, 150).correct(0))
    }
}
