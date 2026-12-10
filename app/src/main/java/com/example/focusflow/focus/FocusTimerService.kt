package com.example.focusflow.focus

import android.os.PowerManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.focusflow.MainActivity
import com.example.focusflow.R
import com.example.focusflow.domain.FocusPhase
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Keeps the process alive while a timer is active and shows the ongoing notification.
 * Phase ends are announced on a separate high-importance channel (sound + vibration).
 */
@AndroidEntryPoint
class FocusTimerService : Service() {

    @Inject lateinit var controller: FocusTimerController

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // Keeps the CPU ticking with the screen off, so the end of a phase is announced on time.
    private val wakeLock by lazy {
        getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "FocusFlow:timer")
            .apply { setReferenceCounted(false) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannels()
        ServiceCompat.startForeground(
            this, ONGOING_ID, ongoingNotification(controller.state.value.phase, "--:--"),
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
        )
        scope.launch {
            combine(controller.state, controller.clock) { s, now -> s to s.remaining(now) }.collect { (s, remaining) ->
                if (!s.active) {
                    stopSelf()
                } else {
                    val seconds = (remaining + 999) / 1000
                    val text = "%02d:%02d".format(seconds / 60, seconds % 60)
                    getSystemService(NotificationManager::class.java)
                        .notify(ONGOING_ID, ongoingNotification(s.phase, text))
                }
            }
        }
        scope.launch { controller.phaseEnded.collect { announce(it) } }
        // Held only while a phase is running; the timeout is a safety net for a leaked lock.
        scope.launch {
            controller.state.collect { s ->
                if (s.running) wakeLock.acquire(s.remaining(controller.now()) + 60_000) else release()
            }
        }
        return START_NOT_STICKY
    }

    private fun release() {
        if (wakeLock.isHeld) wakeLock.release()
    }

    override fun onDestroy() {
        release()
        scope.cancel()
        super.onDestroy()
    }

    private fun openApp() = PendingIntent.getActivity(
        this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun phaseLabel(phase: FocusPhase) = getString(
        when (phase) {
            FocusPhase.WORK -> R.string.focus_phase_work
            FocusPhase.SHORT_BREAK -> R.string.focus_phase_break
            FocusPhase.LONG_BREAK -> R.string.focus_phase_long_break
        },
    )

    private fun ongoingNotification(phase: FocusPhase, time: String): Notification =
        NotificationCompat.Builder(this, ONGOING_CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_focus)
            .setContentTitle(phaseLabel(phase))
            .setContentText(time)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openApp())
            .build()

    private fun announce(ended: FocusPhase) {
        val text = getString(
            if (ended == FocusPhase.WORK) R.string.focus_work_done else R.string.focus_break_done,
        )
        val n = NotificationCompat.Builder(this, ALERT_CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_focus)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(openApp())
            .build()
        getSystemService(NotificationManager::class.java).notify(ALERT_ID, n)
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(ONGOING_CHANNEL, getString(R.string.focus_channel_ongoing), NotificationManager.IMPORTANCE_LOW),
        )
        manager.createNotificationChannel(
            NotificationChannel(ALERT_CHANNEL, getString(R.string.focus_channel_alert), NotificationManager.IMPORTANCE_HIGH)
                .apply { enableVibration(true) },
        )
    }

    companion object {
        private const val ONGOING_CHANNEL = "focus_ongoing"
        private const val ALERT_CHANNEL = "focus_alert"
        private const val ONGOING_ID = 1
        private const val ALERT_ID = 2

        fun start(context: Context) {
            androidx.core.content.ContextCompat.startForegroundService(context, Intent(context, FocusTimerService::class.java))
        }
    }
}
