package com.shivavashi.prana.feature.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.annotation.StringRes

/**
 * The home screen widget: a button for each section chosen in [WidgetSettingsActivity].
 * It shows nothing of the user's own.
 */
class ShortcutsWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        draw(context, manager, appWidgetIds)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WidgetChoices(context).remove(appWidgetIds)
    }

    /** The phone was restored from a backup, and its widgets have new ids. Android calls [onUpdate] next. */
    override fun onRestored(context: Context, oldWidgetIds: IntArray, newWidgetIds: IntArray) {
        WidgetChoices(context).move(oldWidgetIds, newWidgetIds)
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
            draw(context, manager, manager.getAppWidgetIds(ComponentName(context, ShortcutsWidget::class.java)))
        }

        private fun draw(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val choices = WidgetChoices(context)
            ids.forEach { manager.updateAppWidget(it, views(context, choices[it])) }
        }

        // The texts are set here too: the launcher doesn't know a language chosen for Prana alone.
        internal fun views(context: Context, shortcuts: Set<Shortcut>) =
            RemoteViews(context.packageName, R.layout.widget_shortcuts).apply {
                removeAllViews(android.R.id.background)
                Shortcut.entries.filter { it in shortcuts }.forEach {
                    addView(android.R.id.background, button(context, it))
                }
            }

        private fun button(context: Context, shortcut: Shortcut) =
            RemoteViews(context.packageName, R.layout.widget_shortcut).apply {
                setTextViewText(R.id.widget_emoji, shortcut.emoji)
                setTextViewText(R.id.widget_label, context.getString(shortcut.label))
                setOnClickPendingIntent(R.id.widget_button, openIntent(context, shortcut))
            }

        private fun openIntent(context: Context, shortcut: Shortcut) = PendingIntent.getActivity(
            context,
            0,
            // The action tells the pending intents apart; extras wouldn't.
            Intent(shortcut.action).setPackage(context.packageName)
                .setComponent(context.packageManager.getLaunchIntentForPackage(context.packageName)?.component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}

private const val ACTION_PREFIX = "com.shivavashi.prana.OPEN_"

/** The same as on Home, as is [label]; `AppNavigationTest` compares them. */
val Shortcut.emoji: String
    get() = when (this) {
        Shortcut.JAPA -> "📿"
        Shortcut.SANKALPA -> "🙏"
        Shortcut.BREATHE -> "🌬️"
        Shortcut.SILENCE -> "🤫"
        Shortcut.LOTUS -> "🌸"
    }

val Shortcut.label: Int
    @StringRes get() = when (this) {
        Shortcut.JAPA -> R.string.widget_japa
        Shortcut.SANKALPA -> R.string.widget_sankalpa
        Shortcut.BREATHE -> R.string.widget_breathe
        Shortcut.SILENCE -> R.string.widget_silence
        Shortcut.LOTUS -> R.string.widget_lotus
    }

private val Shortcut.action: String get() = ACTION_PREFIX + name

/** The shortcut that an intent to the app's activity asks for, if any. */
fun Intent.shortcut(): Shortcut? = Shortcut.entries.find { it.action == action }
