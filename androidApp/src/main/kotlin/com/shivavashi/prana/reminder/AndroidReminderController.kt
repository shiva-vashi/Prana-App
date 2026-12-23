package com.shivavashi.prana.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import com.shivavashi.prana.AppOnScreen
import com.shivavashi.prana.R
import com.shivavashi.prana.canNotify
import com.shivavashi.prana.common.logging.AppLogger
import com.shivavashi.prana.domain.usecase.ObserveRemindersUseCase
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import com.shivavashi.prana.domain.usecase.isPastItsHours
import com.shivavashi.prana.domain.usecase.nextReminder
import com.shivavashi.prana.feature.reminder.ReminderController
import com.shivavashi.prana.feature.reminder.follow
import com.shivavashi.prana.feature.reminder.logFailure
import com.shivavashi.prana.model.Reminder
import com.shivavashi.prana.openAppIntent
import com.shivavashi.prana.openExactAlarmSettings
import com.shivavashi.prana.setWakingAlarm
import kotlinx.coroutines.flow.first
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Binds the Android reminders; [com.shivavashi.prana.PranaApplication] adds it to the graph. */
val androidReminderModule = module {
    single { AppOnScreen() }
    single {
        AndroidReminderController(androidContext(), get(), get(), get(), get(), get())
    } bind ReminderController::class
}

/**
 * The reminders on Android: one alarm for each, on time only if the user allowed "Alarms & reminders".
 * [ReminderReceiver] shows the notification and sets that reminder's next alarm;
 * [ReminderRescheduleReceiver] sets them all again whenever Android drops them or the clock moves;
 * [keepInStep] follows every change, such as an edit, a restored backup or a sankalpa that is no longer over.
 */
class AndroidReminderController(
    context: Context,
    private val observe: ObserveRemindersUseCase,
    private val clock: Clock,
    private val timeZone: TimeZoneProvider,
    private val logger: AppLogger,
    private val appOnScreen: AppOnScreen,
) : ReminderController {

    private val context = context.applicationContext
    private val alarms = this.context.getSystemService(AlarmManager::class.java)
    private val notifications = NotificationManagerCompat.from(this.context)

    /** The reminders this process has set an alarm for, by id. Only used on the main thread. */
    private val scheduled = mutableMapOf<Long, Reminder>()

    /** When each alarm was set for, by reminder id. It outlives the process, as the alarms do. */
    private val alarmTimes = this.context.getSharedPreferences("reminder_alarms", Context.MODE_PRIVATE)

    override val skipsKeptDays: Boolean = true
    override val limitsRepeats: Boolean = false

    override suspend fun isAllowed(): Boolean = notifications.canNotify(CHANNEL_ID)

    override fun isExact(): Boolean = alarms.canScheduleExactAlarms()

    override fun openExactSettings() = context.openExactAlarmSettings()

    /** Sets the alarm of [reminder], in place of the one set for the same id before. */
    internal fun schedule(reminder: Reminder, at: Instant = next(reminder)) {
        setAlarm(reminder.id, at)
        scheduled[reminder.id] = reminder
    }

    internal fun cancel(id: Long) {
        alarms.cancel(alarmIntent(id))
        alarmTimes.edit { remove(id.toString()) }
        scheduled -= id
    }

    private fun next(reminder: Reminder): Instant = nextReminder(clock.now(), reminder, timeZone.current())

    /** It still arrives while the phone sleeps in the early morning. */
    private fun setAlarm(id: Long, at: Instant) {
        alarms.setWakingAlarm(at, alarmIntent(id))
        alarmTimes.edit { putLong(id.toString(), at.toEpochMilliseconds()) }
    }

    /**
     * Sets every alarm once, then goes on setting and removing them as the reminders and sankalpas change.
     * An alarm that is already right is left alone: it may be due but held back by Android, and setting it
     * for the next time would skip it. The first time, that is known only from [alarmTimes].
     *
     * An alarm that can't be set is logged. It holds up no other, and is tried again with the next change.
     */
    suspend fun keepInStep() {
        // Only then: later on, alarmTimes may still have the time from before an edit that failed.
        var isFirstTime = true
        observe().follow(logger) { items ->
            val active = items.filter { it.isActive }.map { it.reminder }
            val ids = active.map { it.id }.toSet()
            // The scheduled ones too: a deleted reminder is no longer in the list.
            (scheduled.keys + items.map { it.reminder.id } - ids).forEach { logger.logFailure { cancel(it) } }
            active.filter { scheduled[it.id] != it }.forEach { reminder ->
                logger.logFailure {
                    val waiting = if (isFirstTime && reminder.id !in scheduled) waitingAlarm(reminder) else null
                    schedule(reminder, waiting ?: next(reminder))
                }
            }
            isFirstTime = false
        }
    }

    /** The alarm that must come before the next one: Android holds it back, or it is the second try of [onAlarm]. */
    private fun waitingAlarm(reminder: Reminder): Instant? =
        alarmTimes.getLong(reminder.id.toString(), 0).let(Instant::fromEpochMilliseconds)
            .takeIf { it > clock.now() - LONGEST_HOLD && it < next(reminder) }

    /**
     * Sets every alarm again from what is saved, and removes those of reminders that are off or over.
     * With [keepsLate], one that is due but held back by Android comes now instead of being skipped.
     */
    suspend fun reschedule(keepsLate: Boolean = false) = observe().first().forEach { item ->
        val reminder = item.reminder
        logger.logFailure {
            if (item.isActive) {
                schedule(reminder, (if (keepsLate) waitingAlarm(reminder) else null) ?: next(reminder))
            } else {
                cancel(reminder.id)
            }
        }
    }

    /**
     * The alarm of the reminder [id] went off: set its next one, then show it if it still makes sense and the
     * app is not in use.
     */
    suspend fun onAlarm(id: Long) {
        // Stays only if the reminder can't be read now, so that it is late instead of silent for good.
        setAlarm(id, clock.now() + RETRY_DELAY)
        val item = observe().first().find { it.reminder.id == id && it.isActive } ?: return cancel(id)
        schedule(item.reminder)
        val isLeftOut = item.isKeptToday || isPastItsHours(item.reminder, clock.now(), timeZone.current())
        if (!isLeftOut && !appOnScreen.isOnScreen && isAllowed()) show(isForVow = item.reminder.vowId != null)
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
            .setContentIntent(openAppIntent(context))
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

    companion object {
        const val CHANNEL_ID = "daily_reminder"

        /** One for all, so a new reminder takes the place of an unread one. */
        const val NOTIFICATION_ID = 1
        const val EXTRA_ID = "reminder_id"
        private val RETRY_DELAY = 15.minutes

        /** Android holds an inexact alarm back for an hour at most. */
        private val LONGEST_HOLD = 1.hours
    }
}
