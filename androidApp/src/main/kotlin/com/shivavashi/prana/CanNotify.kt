package com.shivavashi.prana

import androidx.core.app.NotificationManagerCompat

/** Notifications can be off for the whole app, or only for the channel [channelId]. */
internal fun NotificationManagerCompat.canNotify(channelId: String): Boolean = areNotificationsEnabled() &&
    getNotificationChannelCompat(channelId)?.importance != NotificationManagerCompat.IMPORTANCE_NONE
