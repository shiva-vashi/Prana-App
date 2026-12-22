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
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Binds the Android reminders; [com.shivavashi.prana.PranaApplication] adds it to the graph. */
val reminderModule = module {
    single { AndroidReminderController(androidContext(), get(), get()) } bind ReminderController::class
}

/**
 * The reminders on Android: one inexact alarm for each, which needs no exact-alarm permission.
 * [ReminderReceiver] shows the notification and sets that reminder's next alarm;
 * [ReminderRescheduleReceiver] sets them all again whenever Android drops them or the clock moves;
 * [keepInStep] follows every other change, such as a restored backup or a sankalpa that is no longer over.
 */
@Suppress("TooManyFunctions") // one per thing Android needs for a reminder
class AndroidReminderController(
    context: Context,
    private val observe: ObserveRemindersUseCase,
    private val clock: Clock,
    // A provider, not a value: the zone can change while the process is alive.
    private val timeZone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : ReminderController {

    private val context = context.applicationContext
    private val alarms = this.context.getSystemService(AlarmManager::class.java)
    private val notifications = NotificationManagerCompat.from(this.context)

    /** The reminders this process has set an alarm for, by id. Only used on the main thread. */
    private val scheduled = mutableMapOf<Long, Reminder>()

    override val skipsKeptDays: Boolean = true
    override val limitsRepeats: Boolean = false

    /** Notifications can be off for the whole app, or only for the reminders' channel. */
    override suspend fun isAllowed(): Boolean = notifications.areNotificationsEnabled() &&
        notifications.getNotificationChannelCompat(CHANNEL_ID)?.importance != NotificationManagerCompat.IMPORTANCE_NONE

    override suspend fun schedule(reminder: Reminder) {
        val next = nextReminder(clock.now(), reminder, timeZone())
        setAlarm(reminder.id, next)
        scheduled[reminder.id] = reminder
    }

    override suspend fun cancel(id: Long) {
        alarms.cancel(alarmIntent(id))
        scheduled -= id
    }

    /** Inexact, so up to an hour late, but it still arrives while the phone sleeps in the early morning. */
    private fun setAlarm(id: Long, at: Instant) =
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilliseconds(), alarmIntent(id))

    /**
     * Sets every alarm once, then goes on setting and removing them as the reminders and sankalpas change.
     * An alarm that is already right is left alone: it may be due but held back by Android, and setting it
     * again would skip it.
     */
    suspend fun keepInStep() = observe().collect { items ->
        val active = items.filter { it.isActive }.map { it.reminder }
        val ids = active.map { it.id }.toSet()
        // The scheduled ones too: a deleted reminder is no longer in the list.
        (scheduled.keys + items.map { it.reminder.id } - ids).forEach { cancel(it) }
        active.filter { scheduled[it.id] != it }.forEach { schedule(it) }
    }

    /** Sets every alarm again from what is saved, and removes those of reminders that are off or over. */
    suspend fun reschedule() = observe().first().forEach {
        if (it.isActive) schedule(it.reminder) else cancel(it.reminder.id)
    }

    /** The alarm of the reminder [id] went off: set its next one, then show it if it still makes sense. */
    suspend fun onAlarm(id: Long) {
        // Stays only if the reminder can't be read now, so that it is late instead of silent for good.
        setAlarm(id, clock.now() + RETRY_DELAY)
        val item = observe().first().find { it.reminder.id == id && it.isActive } ?: return cancel(id)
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
        private val RETRY_DELAY = 15.minutes
    }
}
