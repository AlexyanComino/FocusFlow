package com.example.focusflow.focus

import android.os.SystemClock
import com.example.focusflow.core.DispatcherProvider
import com.example.focusflow.domain.FocusConfig
import com.example.focusflow.domain.FocusPhase
import com.example.focusflow.domain.FocusTimerState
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

/** The timer and its ticking loop, shared by the Focus screen and [FocusTimerService]. */
@Singleton
class FocusTimerController @Inject constructor(dispatchers: DispatcherProvider) {

    private val scope = CoroutineScope(SupervisorJob() + dispatchers.default)
    private var ticker: Job? = null

    private val _state = MutableStateFlow(FocusTimerState())
    val state: StateFlow<FocusTimerState> = _state.asStateFlow()

    /** Emits the phase that just ended, so the service can alert the user. */
    private val _phaseEnded = MutableSharedFlow<FocusPhase>(extraBufferCapacity = 4)
    val phaseEnded: SharedFlow<FocusPhase> = _phaseEnded.asSharedFlow()

    fun now(): Long = SystemClock.elapsedRealtime()

    /** Changes every tick; combine with [state] to display the remaining time. */
    private val _now = MutableStateFlow(now())
    val clock: StateFlow<Long> = _now.asStateFlow()

    fun configure(config: FocusConfig) = _state.update {
        // Only while idle, so a running phase is never cut short by a settings change.
        if (it.active) it else FocusTimerState(config = config)
    }

    fun start() {
        _state.update { it.start(now()) }
        startTicker()
    }

    fun pause() = _state.update { it.pause(now()) }

    fun resume() {
        _state.update { it.resume(now()) }
        startTicker()
    }

    fun stop() {
        ticker?.cancel()
        _state.update { it.stop() }
    }

    /** Skips a break; work phases cannot be skipped, stop them instead. */
    fun skipBreak() {
        val s = _state.value
        if (s.active && s.phase != FocusPhase.WORK) _state.update { it.advance(now()) }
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
                    _state.value = s.advance(now)
                    _phaseEnded.tryEmit(s.phase)
                }
            }
        }
    }
}
