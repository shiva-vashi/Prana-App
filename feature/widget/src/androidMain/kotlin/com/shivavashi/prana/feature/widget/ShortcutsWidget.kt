package com.shivavashi.prana.feature.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.os.LocaleList
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.os.BundleCompat
import com.shivavashi.prana.designsystem.PageIcons
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The home screen widget: a button for each section chosen in [WidgetSettingsActivity], and Home's shortcuts if the
 * user wants them there, without the sections that these already open. Only Home's can show the user's own words.
 * [widgetGrid] divides them over rows for the size of the widget.
 */
class ShortcutsWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetChoices(context).takeRestored(appWidgetIds)
        draw(context, manager, appWidgetIds)
    }

    /** The user resized the widget, or the launcher gives it another size. */
    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        draw(context, manager, intArrayOf(appWidgetId))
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
            draw(context, manager, placedIds(context))
        }

        /** The ids of the widgets on the home screen. */
        internal fun placedIds(context: Context): IntArray = context.getSystemService(AppWidgetManager::class.java)
            ?.getAppWidgetIds(ComponentName(context, ShortcutsWidget::class.java)) ?: intArrayOf()

        private fun draw(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val choices = WidgetChoices(context)
            val home = WidgetHomeShortcuts(context).buttons
            ids.forEach { id ->
                val sizes = widgetSizes(manager.getAppWidgetOptions(id))
                manager.updateAppWidget(id, views(context, choices[id], home, sizes))
            }
        }

        // The texts are set here too: the launcher doesn't know a language chosen for Prana alone.
        internal fun views(
            context: Context,
            choice: WidgetChoice,
            home: List<HomeButton>,
            sizes: List<SizeF>,
        ): RemoteViews {
            val shown = if (choice.hasHomeShortcuts) home else emptyList()
            // Home can have no shortcuts, and a widget without a button would be of no use.
            val isBlank = shown.isEmpty() && choice.sections.isEmpty()
            val chosen = if (isBlank) WidgetChoices.DEFAULT.sections else choice.sections
            val homeIds = shown.map { it.id }.toSet()
            val (before, after) = listOf(chosen.take(choice.homeShortcutsAt), chosen.drop(choice.homeShortcutsAt))
                .map { part -> part.filterNot { it.isCoveredBy(homeIds) } }
            // One picture for every size of the widget, large enough for the roomiest.
            val density = context.resources.displayMetrics.density
            val pictures = (shown.map { it.icon } + chosen.map { it.icon }).distinct()
                .associateWith { it.toBitmap((MAX_ICON_SIZE * density).roundToInt()) }
            fun List<Shortcut>.buttons() =
                map { WidgetButton(pictures.getValue(it.icon), context.getString(it.label), it) }
            val buttons = before.buttons() +
                shown.map { WidgetButton(pictures.getValue(it.icon), it.name, HomeShortcut(it.id)) } +
                after.buttons()
            // The launcher takes the one for the size it gives the widget, also when the phone is turned.
            return RemoteViews(sizes.associateWith { grid(context, buttons, it) })
        }

        private fun grid(context: Context, buttons: List<WidgetButton>, size: SizeF): RemoteViews {
            val grid = widgetGrid(
                buttons.size,
                size.width - 2 * WIDGET_PADDING,
                size.height - 2 * WIDGET_PADDING,
                context.resources.configuration.fontScale,
            )
            val left = buttons.iterator()
            val rows = grid.rows.map { count ->
                RemoteViews(context.packageName, R.layout.widget_row)
                    .fill(R.id.widget_row, List(count) { button(context, left.next(), grid) })
            }
            return RemoteViews(context.packageName, R.layout.widget_shortcuts).fill(android.R.id.background, rows)
        }

        private fun RemoteViews.fill(parent: Int, children: List<RemoteViews>) = apply {
            removeAllViews(parent)
            children.forEach { addView(parent, it) }
        }

        private fun button(context: Context, button: WidgetButton, grid: WidgetGrid): RemoteViews {
            val isRoomy = grid.look == ButtonLook.ROOMY
            val layout = if (isRoomy) R.layout.widget_shortcut else R.layout.widget_shortcut_small
            return RemoteViews(context.packageName, layout).apply {
                setImageViewBitmap(R.id.widget_icon, button.picture)
                setTextViewText(R.id.widget_label, button.name)
                setInt(R.id.widget_label, "setMaxLines", grid.labelLines)
                if (grid.look == ButtonLook.ICON_ONLY) {
                    val iconSize = min(MAX_ICON_SIZE, ICON_SHARE * min(grid.cellWidth, grid.cellHeight))
                    setViewLayoutWidth(R.id.widget_icon, iconSize, TypedValue.COMPLEX_UNIT_DIP)
                    setViewLayoutHeight(R.id.widget_icon, iconSize, TypedValue.COMPLEX_UNIT_DIP)
                    setViewVisibility(R.id.widget_label, View.GONE)
                    setContentDescription(R.id.widget_button, button.name)
                }
                setOnClickPendingIntent(R.id.widget_button, openIntent(context, button.target))
            }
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

private class WidgetButton(val picture: Bitmap, val name: String, val target: WidgetTarget)

/** The sizes in dp that the launcher gives the widget, such as one upright and one on its side. Never empty. */
internal fun widgetSizes(options: Bundle): List<SizeF> {
    val exact = BundleCompat
        .getParcelableArrayList(options, AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java).orEmpty()
    // An older launcher tells only the range: narrow and high upright, wide and low on its side.
    val range = listOf(
        SizeF(
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).toFloat(),
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).toFloat(),
        ),
        SizeF(
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH).toFloat(),
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT).toFloat(),
        ),
    )
    return listOf(exact, range).map { sizes -> sizes.filter { it.width > 0 && it.height > 0 }.distinct() }
        .firstOrNull { it.isNotEmpty() }?.take(MAX_SIZES) ?: listOf(NEW_WIDGET_SIZE)
}

/** RemoteViews refuses more. */
private const val MAX_SIZES = 16

/** About 3 by 1 cells, as in shortcuts_widget_info.xml, for a launcher that tells no size. */
private val NEW_WIDGET_SIZE = SizeF(200f, 100f)

/** On each side, in dp, as in widget_shortcuts.xml. */
private const val WIDGET_PADDING = 4f

/** The largest icon, in dp, as in styles_widget.xml, and the share of the button that one without a name takes. */
private const val MAX_ICON_SIZE = 24f
private const val ICON_SHARE = 0.7f

private const val ACTION_PREFIX = "com.shivavashi.prana.OPEN_"

/** Followed by the shortcut's id. No section has such a name. */
private const val HOME_ACTION_PREFIX = "com.shivavashi.prana.OPEN_SHORTCUT:"

/** The same as its shortcut's on Home, and [label] the same as its tile's; `AppNavigationTest` compares them. */
val Shortcut.icon: ImageVector
    get() = when (this) {
        Shortcut.JAPA -> PageIcons.Japa
        Shortcut.SANKALPA -> PageIcons.Sankalpa
        Shortcut.BREATHE -> PageIcons.Breathe
        Shortcut.SILENCE -> PageIcons.Silence
        Shortcut.LOTUS -> PageIcons.Lotus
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
