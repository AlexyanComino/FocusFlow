package com.example.focusflow.focus

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.focusflow.core.DispatcherProvider
import com.example.focusflow.data.SettingsStore
import com.example.focusflow.domain.repository.WorkSessionRepository
import com.example.focusflow.fakes.FakeWorkSessionRepository
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** What study time ends up recorded. Runs on a device for the real SharedPreferences. */
@RunWith(AndroidJUnit4::class)
class FocusTimerControllerTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    /** Moves both clocks, so no test has to wait for a real minute. */
    private var passed = 0L
    private val wallClock = object : Clock() {
        override fun instant(): Instant = Instant.parse("2026-01-10T12:00:00Z").plusMillis(passed)
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId) = this
    }

    private val backend = FakeWorkSessionRepository()
    private var online = true
    /** Holds uploads back, as a slow network would. */
    private var network = CompletableDeferred(Unit)
    private val sessions = object : WorkSessionRepository by backend {
        override suspend fun recordCompletedSession(taskId: String, startedAt: Instant, minutes: Int): Result<Unit> {
            network.await()
            return if (online) backend.recordCompletedSession(taskId, startedAt, minutes) else Result.failure(IOException())
        }
    }

    private val dispatchers = object : DispatcherProvider {
        override val main = Dispatchers.Unconfined
        override val io = Dispatchers.Unconfined
        override val default = Dispatchers.Unconfined
    }

    private val controllers = mutableListOf<FocusTimerController>()

    /** A new instance stands for a new process: only the SharedPreferences are shared. */
    private fun controller() = FocusTimerController(
        dispatchers, sessions, wallClock, SettingsStore(context), { 1_000_000 + passed }, context,
    ).also { controllers += it }

    private fun pass(minutes: Int) {
        passed += minutes * 60_000L
    }

    private fun recorded() = backend.sessions.map { it.taskId to it.actualMinutes }

    @Before
    @After
    fun clearPreferences() {
        controllers.forEach { it.pause() }
        listOf("focus_pending", "settings").forEach {
            context.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @Test
    fun stoppingRecordsTheMinutesWorked() {
        val timer = controller()
        timer.start("a")
        pass(10)
        timer.stop()
        assertEquals(listOf("a" to 10), recorded())
    }

    @Test
    fun lessThanAMinuteIsNotRecorded() {
        val timer = controller()
        timer.start("a")
        timer.stop()
        controller().recoverInterrupted()
        assertEquals(emptyList<Pair<String, Int?>>(), recorded())
    }

    @Test
    fun aFailedUploadIsRetried() {
        val timer = controller()
        online = false
        timer.start("a")
        pass(10)
        timer.stop()
        assertEquals(emptyList<Pair<String, Int?>>(), recorded())

        online = true
        controller().recoverInterrupted()
        controller().recoverInterrupted()
        assertEquals(listOf("a" to 10), recorded())
    }

    @Test
    fun aLaterSessionDoesNotOverwriteOneStillWaiting() {
        val timer = controller()
        online = false
        timer.start("a")
        pass(10)
        timer.stop()
        timer.start("b")
        pass(5)
        timer.stop()

        online = true
        controller().recoverInterrupted()
        assertEquals(listOf("a" to 10, "b" to 5), recorded().sortedBy { it.first })
    }

    @Test
    fun aRetryDuringASlowUploadDoesNotRecordTwice() {
        val timer = controller()
        network = CompletableDeferred()
        timer.start("a")
        pass(10)
        timer.stop()
        timer.recoverInterrupted() // the Focus tab is opened again before the upload ends

        network.complete(Unit)
        assertEquals(listOf("a" to 10), recorded())
    }

    @Test
    fun aSessionCutOffByProcessDeathIsCredited() {
        controller().start("a")
        pass(10)
        Thread.sleep(700) // the ticker notes that the session is still alive
        controllers.single().pause()

        controller().recoverInterrupted()
        assertEquals(listOf("a" to 10), recorded())
    }
}
