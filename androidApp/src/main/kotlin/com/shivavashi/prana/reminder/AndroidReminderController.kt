package com.shivavashi.prana.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.shivavashi.prana.MainActivity
import com.shivavashi.prana.R
import com.shivavashi.prana.domain.repository.ReminderRepository
import com.shivavashi.prana.domain.usecase.nextReminder
import com.shivavashi.prana.feature.counter.reminder.ReminderController
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.Clock

/** Binds the Android reminder; [com.shivavashi.prana.PranaApplication] adds it to the graph. */
val reminderModule = module {
    single { AndroidReminderController(androidContext(), get()) } bind ReminderController::class
}

/**
 * The daily reminder on Android: one inexact alarm at a time, which needs no exact-alarm permission.
 * [ReminderReceiver] shows the notification and sets the next day's alarm; [ReminderRescheduleReceiver]
 * sets it again whenever Android drops it or the clock moves.
 */
class AndroidReminderController(
    context: Context,
    private val repository: ReminderRepository,
    private val clock: Clock = Clock.System,
    // A provider, not a value: the zone can change while the process is alive.
    private val timeZone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : ReminderController {

    private val context = context.applicationContext
    private val alarms = this.context.getSystemService(AlarmManager::class.java)
    private val notifications = NotificationManagerCompat.from(this.context)

    /** Notifications can be off for the whole app, or only for the reminder's channel. */
    override suspend fun isAllowed(): Boolean = notifications.areNotificationsEnabled() &&
        notifications.getNotificationChannelCompat(CHANNEL_ID)?.importance != NotificationManagerCompat.IMPORTANCE_NONE

    override suspend fun schedule(time: LocalTime) {
        val next = nextReminder(clock.now(), time, timeZone())
        // Inexact, so up to an hour late, but it still arrives while the phone sleeps in the early morning.
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toEpochMilliseconds(), alarmIntent())
    }

    override suspend fun cancel() = alarms.cancel(alarmIntent())

    /** Sets the alarm again from what is saved, or removes it if the reminder is off. */
    suspend fun reschedule() {
        val reminder = repository.observe().first()
        if (reminder.isOn) schedule(reminder.time) else cancel()
    }

    /** The alarm went off: set the next one, then show the notification. */
    suspend fun onAlarm() {
        val reminder = repository.observe().first()
        if (!reminder.isOn) return
        schedule(reminder.time)
        if (isAllowed()) show()
    }

    @Suppress("MissingPermission") // only called when isAllowed
    private fun show() {
        notifications.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.reminder_channel_name))
                .setDescription(context.getString(R.string.reminder_channel_description))
                .build(),
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_reminder)
            .setContentTitle(context.getString(R.string.reminder_title))
            .setContentText(context.getString(R.string.reminder_text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            // Safe on the lock screen: the text never names a count.
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .build()
        notifications.notify(NOTIFICATION_ID, notification)
    }

    private fun alarmIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ReminderReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** The same intent as the launcher's, so an open app comes back on the page it was on. */
    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    companion object {
        const val CHANNEL_ID = "daily_reminder"
        const val NOTIFICATION_ID = 1
    }
}
