package com.shivavashi.prana.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.shivavashi.prana.MainActivity
import com.shivavashi.prana.R
import java.util.concurrent.Executors

/**
 * Home-screen widget that shows a random Bhagavad Gita verse.
 *
 * Android refreshes it every 30 minutes (`updatePeriodMillis` in
 * `res/xml/gita_widget_info.xml`, the shortest period the platform allows; Doze
 * may delay it). The ↻ button shows a new verse at once, and tapping the verse
 * opens the app.
 */
class GitaWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        refresh(context, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT) {
            val manager = AppWidgetManager.getInstance(context)
            refresh(context, manager.getAppWidgetIds(ComponentName(context, GitaWidgetProvider::class.java)))
        }
    }

    /** Reads the verse off the main thread (the JSON file is about 1 MB), then updates every widget. */
    private fun refresh(context: Context, appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        val pending = goAsync()
        val appContext = context.applicationContext
        executor.execute {
            try {
                val sloka = SlokaRepository(appContext).nextSloka()
                val manager = AppWidgetManager.getInstance(appContext)
                appWidgetIds.forEach { id -> manager.updateAppWidget(id, views(appContext, sloka)) }
            } finally {
                pending.finish()
            }
        }
    }

    private fun views(context: Context, sloka: Sloka?): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_gita).apply {
            if (sloka != null) {
                setTextViewText(R.id.gita_reference, context.getString(R.string.gita_widget_reference, sloka.reference))
                setTextViewText(R.id.gita_text, sloka.translation)
            }
            setOnClickPendingIntent(R.id.gita_text, openAppIntent(context))
            setOnClickPendingIntent(R.id.gita_next, nextIntent(context))
        }

    private fun openAppIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun nextIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, GitaWidgetProvider::class.java).setAction(ACTION_NEXT),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val ACTION_NEXT = "com.shivavashi.prana.widget.GITA_NEXT"
        val executor = Executors.newSingleThreadExecutor()
    }
}
