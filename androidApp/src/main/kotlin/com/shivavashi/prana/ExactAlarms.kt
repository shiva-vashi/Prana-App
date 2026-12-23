package com.shivavashi.prana

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import kotlin.time.Instant

/** Wakes the phone at [at] if the user allowed "Alarms & reminders", and otherwise up to an hour later. */
internal fun AlarmManager.setWakingAlarm(at: Instant, intent: PendingIntent) {
    val time = at.toEpochMilliseconds()
    try {
        if (canScheduleExactAlarms()) {
            setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, intent)
            return
        }
    } catch (_: SecurityException) {
        // The user took the permission back just now.
    }
    setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, intent)
}

/** Opens the phone's settings where the user can allow this app "Alarms & reminders". */
internal fun Context.openExactAlarmSettings() = try {
    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", packageName, null))
    startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
} catch (_: ActivityNotFoundException) {
    // Nothing to open; the page already says what to change.
}
