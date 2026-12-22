package com.shivavashi.prana.designsystem.device

import androidx.compose.runtime.Composable

/** Asks the user to allow notifications. */
interface NotificationPermission {
    /** Shows the phone's question, or answers at once if it can no longer be asked. */
    fun request()

    /** Opens the phone's settings, where the user can allow notifications after refusing them. */
    fun openSettings()
}

/** [onAnswered] is called after every [NotificationPermission.request]; read the answer from the platform's own API. */
@Composable
expect fun rememberNotificationPermission(onAnswered: () -> Unit): NotificationPermission
