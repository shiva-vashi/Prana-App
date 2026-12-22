package com.shivavashi.prana.feature.counter.reminder

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalTime

/** Shows the daily reminder. Each platform binds its own: Android's lives in the app shell, iOS's here. */
interface ReminderController {
    /** Whether the phone lets the app show the reminder now; the user can change it at any time in settings. */
    suspend fun isAllowed(): Boolean

    /** Shows the reminder every day at [time], in place of any time set before. */
    suspend fun schedule(time: LocalTime)

    suspend fun cancel()
}

/** Asks the user to allow notifications. */
interface NotificationPermission {
    /** Shows the phone's question, or answers at once if it can no longer be asked. */
    fun request()

    /** Opens the phone's settings, where the user can allow notifications after refusing them. */
    fun openSettings()
}

/** [onAnswered] is called after every [NotificationPermission.request]; read the answer from the controller. */
@Composable
expect fun rememberNotificationPermission(onAnswered: () -> Unit): NotificationPermission
