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
import com.shivavashi.prana.Shortcut

/** The home screen widget: a button each for Japa, Silence and Breathe. It shows nothing of the user's own. */
class ShortcutsWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        manager.updateAppWidget(appWidgetIds, views(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_LOCALE_CHANGED) refresh(context)
    }

    companion object {
        /** Draws every placed widget again, in the app's language now. */
        fun refresh(context: Context) {
            // Null on a device without widgets.
            val manager = context.getSystemService(AppWidgetManager::class.java) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, ShortcutsWidget::class.java))
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, views(context))
        }

        // The texts are set here too: the launcher doesn't know a language chosen for Prana alone.
        internal fun views(context: Context) = RemoteViews(context.packageName, R.layout.widget_shortcuts).apply {
            button(context, Shortcut.JAPA, R.id.widget_japa, R.id.widget_japa_label, R.string.widget_japa)
            button(context, Shortcut.SILENCE, R.id.widget_silence, R.id.widget_silence_label, R.string.widget_silence)
            button(context, Shortcut.BREATHE, R.id.widget_breathe, R.id.widget_breathe_label, R.string.widget_breathe)
        }

        private fun RemoteViews.button(context: Context, shortcut: Shortcut, id: Int, label: Int, text: Int) {
            setTextViewText(label, context.getString(text))
            setOnClickPendingIntent(id, openIntent(context, shortcut))
        }

        private fun openIntent(context: Context, shortcut: Shortcut) = PendingIntent.getActivity(
            context,
            0,
            // The action tells the three pending intents apart; extras wouldn't.
            Intent(context, MainActivity::class.java).setAction(shortcut.action)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}

private const val ACTION_PREFIX = "com.shivavashi.prana.OPEN_"

private val Shortcut.action: String get() = ACTION_PREFIX + name

/** The shortcut that an intent to [MainActivity] asks for, if any. */
internal fun Intent.shortcut(): Shortcut? = Shortcut.entries.find { it.action == action }
