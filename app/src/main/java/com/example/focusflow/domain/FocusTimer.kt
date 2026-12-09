package com.example.focusflow.domain

enum class FocusPhase { WORK, SHORT_BREAK, LONG_BREAK }

data class FocusConfig(
    val workMinutes: Int = 25,
    val breakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val cyclesBeforeLongBreak: Int = 4,
) {
    fun phaseMillis(phase: FocusPhase): Long = 60_000L * when (phase) {
        FocusPhase.WORK -> workMinutes
        FocusPhase.SHORT_BREAK -> breakMinutes
        FocusPhase.LONG_BREAK -> longBreakMinutes
    }
}

/**
 * Pomodoro state machine. Pure: every function gets the current monotonic time [now] in
 * milliseconds, so the timer stays exact when the app is in the background.
 */
data class FocusTimerState(
    val config: FocusConfig = FocusConfig(),
    val phase: FocusPhase = FocusPhase.WORK,
    val remainingMillis: Long = config.phaseMillis(FocusPhase.WORK),
    val running: Boolean = false,
    /** Monotonic time at which the phase ends; only meaningful while [running]. */
    val endsAt: Long = 0,
    /** True from the first start until stop. */
    val active: Boolean = false,
    val completedWork: Int = 0,
) {
    fun remaining(now: Long): Long = if (running) (endsAt - now).coerceAtLeast(0) else remainingMillis

    /** Time already spent in the current phase. */
    fun elapsed(now: Long): Long = config.phaseMillis(phase) - remaining(now)

    fun start(now: Long) = copy(active = true, running = true, endsAt = now + remainingMillis)

    fun pause(now: Long) = if (running) copy(running = false, remainingMillis = remaining(now)) else this

    fun resume(now: Long) = if (active && !running) copy(running = true, endsAt = now + remainingMillis) else this

    fun stop() = FocusTimerState(config = config)

    /** Ends the current phase and starts the next one. */
    fun advance(now: Long): FocusTimerState {
        val worked = if (phase == FocusPhase.WORK) completedWork + 1 else completedWork
        val next = when {
            phase != FocusPhase.WORK -> FocusPhase.WORK
            worked % config.cyclesBeforeLongBreak == 0 -> FocusPhase.LONG_BREAK
            else -> FocusPhase.SHORT_BREAK
        }
        val duration = config.phaseMillis(next)
        return copy(phase = next, remainingMillis = duration, endsAt = now + duration, running = true, completedWork = worked)
    }

    /** Whether the running phase has reached its end. */
    fun isFinished(now: Long) = running && now >= endsAt
}

/**
 * Minutes to credit for a focus phase that was cut off (app killed): from its start until the last
 * time we saw it alive, at most [capMinutes].
 * shortcut: time spent paused before the kill is counted, which slightly over-credits.
 */
fun interruptedMinutes(startedAtMillis: Long, lastSeenMillis: Long, capMinutes: Int): Int =
    ((lastSeenMillis - startedAtMillis) / 60_000).toInt().coerceIn(0, capMinutes)
