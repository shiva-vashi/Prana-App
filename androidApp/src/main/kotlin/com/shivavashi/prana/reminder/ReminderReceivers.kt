package com.shivavashi.prana.reminder

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shivavashi.prana.runAsync
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Receives the reminders' own alarms. */
class ReminderReceiver :
    BroadcastReceiver(),
    KoinComponent {
    private val reminder: AndroidReminderController by inject()

    override fun onReceive(context: Context, intent: Intent) = runAsync {
        reminder.onAlarm(intent.getLongExtra(AndroidReminderController.EXTRA_ID, 0))
    }
}

/**
 * Sets the alarms again after what drops them (a restart, an app update) or makes their time wrong (a new
 * clock time or time zone), and to set exact ones once the user allows them.
 */
class ReminderRescheduleReceiver :
    BroadcastReceiver(),
    KoinComponent {
    private val reminder: AndroidReminderController by inject()

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            in keepingLate -> runAsync { reminder.reschedule(keepsLate = true) }
            in startingAfresh -> runAsync { reminder.reschedule() }
        }
    }

    private companion object {
        /** A reminder that Android is holding back still comes. */
        val keepingLate = setOf(
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )

        /** One missed while the phone was off isn't made up, and a new zone has its own local times. */
        val startingAfresh = setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIMEZONE_CHANGED)
    }
}
