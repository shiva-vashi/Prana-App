package com.shivavashi.prana.feature.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.LocaleList
import android.widget.RemoteViews
import androidx.annotation.StringRes
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The home screen widget: a button for each section chosen in [WidgetSettingsActivity], and Home's shortcuts if the
 * user wants them there, without the sections that these already open. Only Home's can show the user's own words.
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
        /** Changes with the app's language, for the names that [followHomeShortcuts] copies. */
        internal val languages = MutableStateFlow(LocaleList.getEmptyLocaleList())

        /** Draws every placed widget again, in the app's language now. */
        fun refresh(context: Context) {
            languages.value = context.resources.configuration.locales
            // Null on a device without widgets.
            val manager = context.getSystemService(AppWidgetManager::class.java) ?: return
            draw(context, manager, manager.getAppWidgetIds(ComponentName(context, ShortcutsWidget::class.java)))
        }

        private fun draw(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val choices = WidgetChoices(context)
            val home = WidgetHomeShortcuts(context).buttons
            ids.forEach { manager.updateAppWidget(it, views(context, choices[it], home)) }
        }

        // The texts are set here too: the launcher doesn't know a language chosen for Prana alone.
        internal fun views(context: Context, choice: WidgetChoice, home: List<HomeButton>): RemoteViews {
            val shown = if (choice.hasHomeShortcuts) home else emptyList()
            // Home can have no shortcuts, and a widget without a button would be of no use.
            val isBlank = shown.isEmpty() && choice.sections.isEmpty()
            val chosen = if (isBlank) WidgetChoices.DEFAULT.sections else choice.sections
            val homeIds = shown.map { it.id }.toSet()
            val sections = chosen.filterNot { it.isCoveredBy(homeIds) }
            val homeRow = shown.map {
                button(context, R.layout.widget_shortcut_small, it.icon, it.name, HomeShortcut(it.id)).apply {
                    // Two rows leave no room for a second line.
                    if (sections.isEmpty()) setInt(R.id.widget_label, "setMaxLines", 2)
                }
            }
            val sectionLayout = if (shown.isEmpty()) R.layout.widget_shortcut else R.layout.widget_shortcut_small
            val sectionRow = sections
                .map { button(context, sectionLayout, it.emoji, context.getString(it.label), it) }
            val rows = listOf(homeRow, sectionRow).filter { it.isNotEmpty() }
            return if (rows.size == 1) {
                RemoteViews(context.packageName, R.layout.widget_shortcuts).fill(android.R.id.background, rows.single())
            } else {
                RemoteViews(context.packageName, R.layout.widget_two_rows)
                    .fill(R.id.widget_first_row, rows.first())
                    .fill(R.id.widget_second_row, rows.last())
            }
        }

        private fun RemoteViews.fill(row: Int, buttons: List<RemoteViews>) = apply {
            removeAllViews(row)
            buttons.forEach { addView(row, it) }
        }

        private fun button(context: Context, layout: Int, icon: String, name: String, target: WidgetTarget) =
            RemoteViews(context.packageName, layout).apply {
                setTextViewText(R.id.widget_emoji, icon)
                setTextViewText(R.id.widget_label, name)
                setOnClickPendingIntent(R.id.widget_button, openIntent(context, target))
            }

        private fun openIntent(context: Context, target: WidgetTarget) = PendingIntent.getActivity(
            context,
            0,
            // The action tells the pending intents apart; extras wouldn't.
            Intent(target.action).setPackage(context.packageName)
                .setComponent(context.packageManager.getLaunchIntentForPackage(context.packageName)?.component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}

private const val ACTION_PREFIX = "com.shivavashi.prana.OPEN_"

/** Followed by the shortcut's id. No section has such a name. */
private const val HOME_ACTION_PREFIX = "com.shivavashi.prana.OPEN_SHORTCUT:"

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

private val WidgetTarget.action: String
    get() = when (this) {
        is Shortcut -> ACTION_PREFIX + name
        is HomeShortcut -> HOME_ACTION_PREFIX + id
    }

/** The shortcut that an intent to the app's activity asks for, if any. */
fun Intent.shortcut(): WidgetTarget? {
    val asked = action ?: return null
    return if (asked.startsWith(HOME_ACTION_PREFIX)) {
        HomeShortcut(asked.removePrefix(HOME_ACTION_PREFIX))
    } else {
        Shortcut.entries.find { it.action == asked }
    }
}
