package com.example.focusflow.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusTimerTest {
    private val config = FocusConfig(workMinutes = 25, breakMinutes = 5, longBreakMinutes = 15, cyclesBeforeLongBreak = 2)
    private val idle = FocusTimerState(config = config)
    private val minute = 60_000L

    @Test
    fun runningTimerCountsDown() {
        val s = idle.start(now = 1_000)
        assertEquals(25 * minute - minute, s.remaining(1_000 + minute))
        assertFalse(s.isFinished(1_000 + 24 * minute))
        assertTrue(s.isFinished(1_000 + 25 * minute))
    }

    @Test
    fun pauseFreezesAndResumeContinues() {
        val paused = idle.start(0).pause(10 * minute)
        assertEquals(15 * minute, paused.remaining(99 * minute))
        val resumed = paused.resume(100 * minute)
        assertEquals(14 * minute, resumed.remaining(101 * minute))
    }

    @Test
    fun longBreakEveryNthCycle() {
        var s = idle.start(0)
        s = s.advance(0)
        assertEquals(FocusPhase.SHORT_BREAK, s.phase)
        s = s.advance(0)
        assertEquals(FocusPhase.WORK, s.phase)
        s = s.advance(0)
        assertEquals(FocusPhase.LONG_BREAK, s.phase)
        assertEquals(2, s.completedWork)
        assertEquals(15 * minute, s.remaining(0))
    }

    @Test
    fun stopResetsButKeepsConfig() {
        val s = idle.start(0).advance(0).stop()
        assertFalse(s.active)
        assertEquals(config, s.config)
        assertEquals(FocusPhase.WORK, s.phase)
        assertEquals(25 * minute, s.remaining(0))
    }

    @Test
    fun elapsedIsTimeSpentInPhase() {
        assertEquals(10 * minute, idle.start(0).elapsed(10 * minute))
    }
}

class InterruptedMinutesTest {
    @Test
    fun creditsTimeUntilLastSeen() = assertEquals(12, interruptedMinutes(0, 12 * 60_000 + 5_000, 25))

    @Test
    fun isCappedAtPhaseLength() = assertEquals(25, interruptedMinutes(0, 90 * 60_000L, 25))

    @Test
    fun neverNegative() = assertEquals(0, interruptedMinutes(10_000, 0, 25))
}
