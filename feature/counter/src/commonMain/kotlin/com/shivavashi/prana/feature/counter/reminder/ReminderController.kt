package com.shivavashi.prana.feature.counter.reminder

import androidx.compose.runtime.Composable
import com.shivavashi.prana.model.Reminder

/** Shows the reminders. Each platform binds its own: Android's lives in the app shell, iOS's here. */
interface ReminderController {
    /** Whether the phone lets the app show reminders now; the user can change it at any time in settings. */
    suspend fun isAllowed(): Boolean

    /** Whether a reminder for a sankalpa is left out on days when everything is ticked already. */
    val skipsKeptDays: Boolean

    /** Whether repeating reminders run out, a day or more ahead, unless the app is opened now and then. */
    val limitsRepeats: Boolean

    /** Shows [reminder] at its time on its days, in place of what was set for the same id before. */
    suspend fun schedule(reminder: Reminder)

    suspend fun cancel(id: Long)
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
