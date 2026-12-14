package com.example.focusflow.focus

import android.content.Context
import com.example.focusflow.core.DispatcherProvider
import com.example.focusflow.data.SettingsStore
import com.example.focusflow.domain.FocusConfig
import com.example.focusflow.domain.FocusPhase
import com.example.focusflow.domain.FocusTimerState
import com.example.focusflow.domain.interruptedMinutes
import com.example.focusflow.domain.repository.WorkSessionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Milliseconds since boot, including sleep. A clock that the wall time cannot move. */
fun interface ElapsedClock {
    fun millis(): Long
}

/** The timer and its ticking loop, shared by the Focus screen and [FocusTimerService]. */
@Singleton
class FocusTimerController @Inject constructor(
    dispatchers: DispatcherProvider,
    private val sessions: WorkSessionRepository,
    private val wallClock: Clock,
    private val settings: SettingsStore,
    private val elapsed: ElapsedClock,
    @ApplicationContext context: Context,
) {

    private val scope = CoroutineScope(SupervisorJob() + dispatchers.default)
    private var ticker: Job? = null

    // The focus phase being timed is mirrored in SharedPreferences, so a session cut off by the
    // process dying is still credited. Finished phases wait in a queue there until they are uploaded.
    private val prefs = context.getSharedPreferences("focus_pending", Context.MODE_PRIVATE)
    private var taskId: String? = null
    private var lastPersist = 0L
    private val uploading = mutableSetOf<String>() // queue entries whose upload has not answered yet

    private val _state = MutableStateFlow(FocusTimerState(FocusConfig(workMinutes = settings.focusMinutes.value)))
    val state: StateFlow<FocusTimerState> = _state.asStateFlow()

    /** Emits the phase that just ended, so the service can alert the user. */
    private val _phaseEnded = MutableSharedFlow<FocusPhase>(extraBufferCapacity = 4)
    val phaseEnded: SharedFlow<FocusPhase> = _phaseEnded.asSharedFlow()

    fun now(): Long = elapsed.millis()

    /** Changes every tick; combine with [state] to display the remaining time. */
    private val _now = MutableStateFlow(now())
    val clock: StateFlow<Long> = _now.asStateFlow()

    fun configure(config: FocusConfig) {
        settings.setFocusMinutes(config.workMinutes) // remembered as the default work length
        apply(config)
    }

    private fun apply(config: FocusConfig) = _state.update {
        // Only while idle, so a running phase is never cut short by a settings change.
        if (it.active) it else FocusTimerState(config = config)
    }

    fun start(taskId: String) {
        this.taskId = taskId
        val s = _state.value
        val now = now()
        // Otherwise the last tick, possibly minutes old, is shown against the new end time.
        _now.value = now
        _state.value = s.start(now)
        if (s.phase == FocusPhase.WORK && !s.active) beginWork(s.config.workMinutes)
        startTicker()
    }

    fun pause() = _state.update { it.pause(now()) }

    fun resume() {
        _now.value = now()
        _state.update { it.resume(_now.value) }
        startTicker()
    }

    /** Returns the upload of the time worked, if there is one to wait for. */
    fun stop(): Job? {
        var upload: Job? = null
        ticker?.cancel()
        val s = _state.value
        if (s.active && s.phase == FocusPhase.WORK) {
            val minutes = (s.elapsed(now()) / 60_000).toInt()
            upload = finishWork(minutes)
        }
        _state.update { it.stop() }
        return upload
    }

    /**
     * Credits a focus phase that was interrupted by the process dying, and retries the uploads that
     * failed. Safe to call repeatedly.
     */
    fun recoverInterrupted() {
        if (!_state.value.active && prefs.contains(KEY_TASK)) {
            val started = prefs.getLong(KEY_STARTED, 0)
            // KEY_MINUTES: a finished phase left by a version that had no queue.
            val closed = prefs.getInt(KEY_MINUTES, -1)
            finishWork(
                if (closed >= 0) closed
                else interruptedMinutes(started, prefs.getLong(KEY_LAST_SEEN, started), prefs.getInt(KEY_CAP, 25)),
            )
        } else {
            uploadQueued()
        }
    }

    private fun beginWork(capMinutes: Int) {
        val startedAt = wallClock.millis()
        prefs.edit()
            .putString(KEY_TASK, taskId).putLong(KEY_STARTED, startedAt)
            .putLong(KEY_LAST_SEEN, startedAt).putInt(KEY_CAP, capMinutes)
            .apply()
    }

    /** Moves the running phase to the upload queue, or drops it if under a minute. */
    @Synchronized
    private fun finishWork(minutes: Int): Job? {
        val id = prefs.getString(KEY_TASK, null) ?: return null
        val edit = prefs.edit()
        if (minutes >= 1) edit.putStringSet(KEY_QUEUE, queued() + "$id|${prefs.getLong(KEY_STARTED, 0)}|$minutes")
        listOf(KEY_TASK, KEY_STARTED, KEY_LAST_SEEN, KEY_CAP, KEY_MINUTES).forEach { edit.remove(it) }
        edit.apply()
        return uploadQueued()
    }

    private fun queued(): Set<String> = prefs.getStringSet(KEY_QUEUE, emptySet()).orEmpty().toSet()

    @Synchronized
    private fun uploaded(entry: String, success: Boolean) {
        if (success) prefs.edit().putStringSet(KEY_QUEUE, queued() - entry).apply()
        uploading -= entry
    }

    /**
     * Whatever fails stays queued. The database refuses a session for another account's task, so one
     * waits until its owner is signed in again.
     * shortcut: a session whose task was deleted is retried forever, drop it if the queue ever grows.
     */
    @Synchronized
    private fun uploadQueued(): Job? {
        val entries = queued() - uploading
        if (entries.isEmpty()) return null
        uploading += entries
        return scope.launch {
            entries.forEach { entry ->
                val (id, startedAt, minutes) = entry.split('|')
                sessions.recordCompletedSession(id, Instant.ofEpochMilli(startedAt.toLong()), minutes.toInt())
                    .also { uploaded(entry, it.isSuccess) }
            }
        }
    }

    /** Skips a break; work phases cannot be skipped, stop them instead. */
    fun skipBreak() {
        val s = _state.value
        if (s.active && s.phase != FocusPhase.WORK) {
            _now.value = now()
            _state.update { it.advance(_now.value) }
        }
    }

    private fun startTicker() {
        if (ticker?.isActive == true) return
        ticker = scope.launch {
            while (true) {
                delay(250)
                val s = _state.value
                if (!s.running) break
                val now = now()
                _now.value = now
                if (s.isFinished(now)) {
                    if (s.phase == FocusPhase.WORK) finishWork(s.config.workMinutes)
                    val next = s.advance(now)
                    _state.value = next
                    if (next.phase == FocusPhase.WORK) beginWork(next.config.workMinutes)
                    _phaseEnded.tryEmit(s.phase)
                } else if (s.phase == FocusPhase.WORK && now - lastPersist > 15_000) {
                    lastPersist = now
                    prefs.edit().putLong(KEY_LAST_SEEN, wallClock.millis()).apply()
                }
            }
        }
    }

    private companion object {
        const val KEY_TASK = "taskId"
        const val KEY_STARTED = "startedAt"
        const val KEY_LAST_SEEN = "lastSeen"
        const val KEY_CAP = "capMinutes"
        const val KEY_MINUTES = "minutes"
        const val KEY_QUEUE = "queue"
    }
}
