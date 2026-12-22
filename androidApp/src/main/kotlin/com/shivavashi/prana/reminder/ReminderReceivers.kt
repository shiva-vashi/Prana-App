package com.shivavashi.prana.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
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
 * clock time or time zone).
 */
class ReminderRescheduleReceiver :
    BroadcastReceiver(),
    KoinComponent {
    private val reminder: AndroidReminderController by inject()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in actions) runAsync { reminder.reschedule() }
    }

    private companion object {
        val actions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}

/** Keeps the broadcast alive while [work] reads the database. */
private fun BroadcastReceiver.runAsync(work: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.Main.immediate).launch {
        try {
            work()
        } finally {
            pending.finish()
        }
    }
}
