package com.shivavashi.prana.feature.reminder

import com.shivavashi.prana.common.logging.AppLogger
import com.shivavashi.prana.domain.usecase.ObserveRemindersUseCase
import com.shivavashi.prana.domain.usecase.ReminderItem
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import com.shivavashi.prana.domain.usecase.nextReminder
import com.shivavashi.prana.feature.reminder.generated.resources.Res
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_notification_text
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_notification_title
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_notification_vow_text
import com.shivavashi.prana.feature.reminder.generated.resources.reminder_notification_vow_title
import com.shivavashi.prana.model.Reminder
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import org.koin.dsl.bind
import org.koin.dsl.module
import platform.Foundation.NSDateComponents
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume
import kotlin.time.Clock
import kotlin.time.Instant

/** Binds the iOS reminders; the iOS entry point adds it to the graph. */
val iosReminderModule = module {
    single { IosReminderController(get(), get(), get(), get()) } bind ReminderController::class
}

/**
 * iOS shows notifications without asking the app, so none can be left out, and keeps [MAX_PENDING] at most.
 * A reminder that comes once a day takes one that iOS repeats for ever, or one for each chosen day of the
 * week. Those that repeat within the day share what is left: their next times, filled up again whenever
 * the app opens. iOS moves all of them with the phone's time zone.
 */
class IosReminderController(
    private val observe: ObserveRemindersUseCase,
    private val clock: Clock,
    private val timeZone: TimeZoneProvider,
    private val logger: AppLogger,
) : ReminderController {

    private val center = UNUserNotificationCenter.currentNotificationCenter()
    private val syncs = Mutex()

    override val skipsKeptDays: Boolean = false
    override val limitsRepeats: Boolean = true

    /**
     * While the app runs, keeps iOS in step with the reminders and stops those whose sankalpa is over.
     * A failure is logged.
     */
    suspend fun keepInStep() = coroutineScope {
        NSNotificationCenter.defaultCenter.addObserverForName(
            name = UIApplicationDidBecomeActiveNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue,
        ) { launch { logger.logFailure { sync() } } }
        observe().map { it.active() }.distinctUntilChanged().follow(logger) { sync() }
    }

    override suspend fun isAllowed(): Boolean = suspendCancellableCoroutine { continuation ->
        center.getNotificationSettingsWithCompletionHandler { settings ->
            val status = settings?.authorizationStatus
            continuation.resume(
                status == UNAuthorizationStatusAuthorized || status == UNAuthorizationStatusProvisional,
            )
        }
    }

    private fun List<ReminderItem>.active() = filter { it.isActive }.map { it.reminder }

    /** All of them, because they share the limit: a change to one can change what is left for the others. */
    private suspend fun sync() = syncs.withLock {
        val (repeating, daily) = observe().first().active().partition { it.repeat != null }
        val fixed = daily.flatMap { reminder -> reminder.triggers().map { reminder to it } }
        val upcoming = repeating.flatMap { reminder -> reminder.nextTimes().map { reminder to it } }
            .sortedBy { it.second }
            .take(MAX_PENDING - fixed.size)
            .map { (reminder, at) -> reminder to at.trigger() }
        val requests = (fixed + upcoming).mapIndexed { index, (reminder, trigger) ->
            UNNotificationRequest.requestWithIdentifier("reminder_$index", content(reminder), trigger)
        }
        // Not all of them: the bell of a silence isn't a reminder.
        center.removePendingNotificationRequestsWithIdentifiers(List(MAX_PENDING) { "reminder_$it" })
        requests.forEach { center.addNotificationRequest(it, withCompletionHandler = null) }
    }

    private suspend fun content(reminder: Reminder): UNMutableNotificationContent {
        val isForVow = reminder.vowId != null
        val title = if (isForVow) Res.string.reminder_notification_vow_title else Res.string.reminder_notification_title
        val text = if (isForVow) Res.string.reminder_notification_vow_text else Res.string.reminder_notification_text
        return UNMutableNotificationContent().apply {
            setTitle(getString(title))
            setBody(getString(text))
            setSound(UNNotificationSound.defaultSound())
        }
    }

    private fun Reminder.triggers(): List<UNCalendarNotificationTrigger> {
        // Null is every day, which takes one notification instead of seven.
        val each: List<DayOfWeek?> = if (days.size == DayOfWeek.entries.size) listOf(null) else days.toList()
        return each.map { day ->
            val at = NSDateComponents().apply {
                hour = time.hour.toLong()
                minute = time.minute.toLong()
                // 1 is Sunday for iOS.
                if (day != null) weekday = (day.isoDayNumber % DayOfWeek.entries.size + 1).toLong()
            }
            UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(at, repeats = true)
        }
    }

    private fun Reminder.nextTimes(): List<Instant> {
        val zone = timeZone.current()
        return generateSequence(nextReminder(clock.now(), this, zone)) { nextReminder(it, this, zone) }
            .take(MAX_PENDING)
            .toList()
    }

    private fun Instant.trigger(): UNCalendarNotificationTrigger {
        val local = toLocalDateTime(timeZone.current())
        val at = NSDateComponents().apply {
            year = local.year.toLong()
            month = local.month.number.toLong()
            day = local.day.toLong()
            hour = local.hour.toLong()
            minute = local.minute.toLong()
        }
        return UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(at, repeats = false)
    }

    private companion object {
        /** iOS drops what an app adds beyond 64, and the bell of a silence needs one. */
        const val MAX_PENDING = 63
    }
}
