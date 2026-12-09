package com.example.focusflow.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.focusflow.domain.Reminder
import com.example.focusflow.domain.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Inexact alarms (no special permission). They do not survive a reboot: they are rebuilt the next
 * time the task list loads.
 * shortcut: no BOOT_COMPLETED receiver, add one if reminders must work before the app is reopened.
 */
@Singleton
class AlarmReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : ReminderScheduler {

    private val prefs = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
    private val alarms = context.getSystemService(AlarmManager::class.java)

    override val enabled: Boolean get() = prefs.getBoolean(KEY_ENABLED, true)

    override fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (!enabled) cancelScheduled()
    }

    override fun schedule(reminders: List<Reminder>) {
        cancelScheduled()
        if (!enabled) return
        reminders.forEach { r ->
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.at.toEpochMilli(), pendingIntent(r))
        }
        prefs.edit().putStringSet(KEY_SCHEDULED, reminders.map { it.key }.toSet()).apply()
    }

    private fun cancelScheduled() {
        prefs.getStringSet(KEY_SCHEDULED, emptySet()).orEmpty().forEach { key ->
            alarms.cancel(PendingIntent.getBroadcast(context, key.hashCode(), baseIntent(), FLAGS))
        }
        prefs.edit().remove(KEY_SCHEDULED).apply()
    }

    private fun baseIntent() = Intent(context, ReminderReceiver::class.java)

    private fun pendingIntent(r: Reminder) = PendingIntent.getBroadcast(
        context, r.key.hashCode(),
        baseIntent().putExtra(ReminderReceiver.EXTRA_TITLE, r.taskTitle).putExtra(ReminderReceiver.EXTRA_KIND, r.kind.name),
        FLAGS,
    )

    private companion object {
        const val KEY_ENABLED = "enabled"
        const val KEY_SCHEDULED = "scheduled"
        const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    }
}
