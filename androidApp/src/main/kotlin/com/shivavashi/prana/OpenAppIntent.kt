package com.shivavashi.prana

import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/**
 * Opens the app from a notification. The same intent as the launcher's, so an open app comes
 * back on the page it was on.
 */
fun openAppIntent(context: Context): PendingIntent = PendingIntent.getActivity(
    context,
    0,
    Intent(context, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)

/** Opens the silence page from the bell's notification, and ends the ringing; see [MainActivity]. */
fun openBellIntent(context: Context): PendingIntent = PendingIntent.getActivity(
    context,
    0,
    Intent(context, MainActivity::class.java).setAction(ACTION_OPEN_BELL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)

internal const val ACTION_OPEN_BELL = "com.shivavashi.prana.silence.OPEN_BELL"
