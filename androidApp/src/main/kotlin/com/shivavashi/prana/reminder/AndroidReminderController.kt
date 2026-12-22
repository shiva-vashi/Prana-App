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
import com.shivavashi.prana.domain.usecase.ObserveRemindersUseCase
import com.shivavashi.prana.domain.usecase.isPastItsHours
import com.shivavashi.prana.domain.usecase.nextReminder
import com.shivavashi.prana.feature.counter.reminder.ReminderController
import com.shivavashi.prana.model.Reminder
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.Clock

/** Binds the Android reminders; [com.shivavashi.prana.PranaApplication] adds it to the graph. */
val reminderModule = module {
    single { AndroidReminderController(androidContext(), get()) } bind ReminderController::class
}

/**
 * The reminders on Android: one inexact alarm for each, which needs no exact-alarm permission.
 * [ReminderReceiver] shows the notification and sets that reminder's next alarm;
 * [ReminderRescheduleReceiver] sets them all again whenever Android drops them or the clock moves.
 */
class AndroidReminderController(
    context: Context,
    private val observe: ObserveRemindersUseCase,
    private val clock: Clock = Clock.System,
    // A provider, not a value: the zone can change while the process is alive.
    private val timeZone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : ReminderController {

    private val context = context.applicationContext
    private val alarms = this.context.getSystemService(AlarmManager::class.java)
    private val notifications = NotificationManagerCompat.from(this.context)

    override val skipsKeptDays: Boolean = true
    override val limitsRepeats: Boolean = false

    /** Notifications can be off for the whole app, or only for the reminders' channel. */
    override suspend fun isAllowed(): Boolean = notifications.areNotificationsEnabled() &&
        notifications.getNotificationChannelCompat(CHANNEL_ID)?.importance != NotificationManagerCompat.IMPORTANCE_NONE

    override suspend fun schedule(reminder: Reminder) {
        val next = nextReminder(clock.now(), reminder, timeZone())
        // Inexact, so up to an hour late, but it still arrives while the phone sleeps in the early morning.
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toEpochMilliseconds(), alarmIntent(reminder.id))
    }

    override suspend fun cancel(id: Long) = alarms.cancel(alarmIntent(id))

    /** Sets every alarm again from what is saved, and removes those of reminders that are off or over. */
    suspend fun reschedule() = observe().first().forEach {
        if (it.isActive) schedule(it.reminder) else cancel(it.reminder.id)
    }

    /** The alarm of the reminder [id] went off: set its next one, then show it if it still makes sense. */
    suspend fun onAlarm(id: Long) {
        val item = observe().first().find { it.reminder.id == id && it.isActive } ?: return
        schedule(item.reminder)
        val isLeftOut = item.isKeptToday || isPastItsHours(item.reminder, clock.now(), timeZone())
        if (!isLeftOut && isAllowed()) show(isForVow = item.reminder.vowId != null)
    }

    @Suppress("MissingPermission") // only called when isAllowed
    private fun show(isForVow: Boolean) {
        notifications.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.reminder_channel_name))
                .setDescription(context.getString(R.string.reminder_channel_description))
                .build(),
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_reminder)
            .setContentTitle(context.getString(if (isForVow) R.string.reminder_vow_title else R.string.reminder_title))
            .setContentText(context.getString(if (isForVow) R.string.reminder_vow_text else R.string.reminder_text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            // Safe on the lock screen: the text never names a count or a sankalpa.
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .build()
        notifications.notify(NOTIFICATION_ID, notification)
    }

    /** The request code keeps the alarms apart: Android ignores extras when it compares intents. */
    private fun alarmIntent(id: Long): PendingIntent = PendingIntent.getBroadcast(
        context,
        id.toInt(),
        Intent(context, ReminderReceiver::class.java).putExtra(EXTRA_ID, id),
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

        /** One for all, so a new reminder takes the place of an unread one. */
        const val NOTIFICATION_ID = 1
        const val EXTRA_ID = "reminder_id"
    }
}
