package com.shivavashi.prana.feature.counter.reminder

import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.reminder_notification_text
import com.shivavashi.prana.feature.counter.generated.resources.reminder_notification_title
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.getString
import org.koin.dsl.module
import platform.Foundation.NSDateComponents
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume

/** Binds the iOS reminder; the iOS entry point adds it to the graph. */
val iosReminderModule = module {
    single<ReminderController> { IosReminderController() }
}

/** One repeating notification. iOS keeps it across restarts and moves it with the phone's time zone. */
class IosReminderController : ReminderController {

    private val center = UNUserNotificationCenter.currentNotificationCenter()

    override suspend fun isAllowed(): Boolean = suspendCancellableCoroutine { continuation ->
        center.getNotificationSettingsWithCompletionHandler { settings ->
            val status = settings?.authorizationStatus
            continuation.resume(
                status == UNAuthorizationStatusAuthorized || status == UNAuthorizationStatusProvisional,
            )
        }
    }

    override suspend fun schedule(time: LocalTime) {
        val content = UNMutableNotificationContent().apply {
            setTitle(getString(Res.string.reminder_notification_title))
            setBody(getString(Res.string.reminder_notification_text))
            setSound(UNNotificationSound.defaultSound())
        }
        val at = NSDateComponents().apply {
            hour = time.hour.toLong()
            minute = time.minute.toLong()
        }
        val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(at, repeats = true)
        // The same identifier replaces the reminder set before.
        val request = UNNotificationRequest.requestWithIdentifier(REQUEST_ID, content, trigger)
        center.addNotificationRequest(request, withCompletionHandler = null)
    }

    override suspend fun cancel() = center.removePendingNotificationRequestsWithIdentifiers(listOf(REQUEST_ID))

    private companion object {
        const val REQUEST_ID = "daily_reminder"
    }
}
