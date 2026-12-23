package com.shivavashi.prana.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.shivavashi.prana.R
import com.shivavashi.prana.feature.widget.GitaWidgetSettings
import com.shivavashi.prana.feature.widget.WidgetTheme
import com.shivavashi.prana.openAppIntent
import com.shivavashi.prana.runAsync
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Home-screen widget that shows a Bhagavad Gita verse.
 *
 * Android wakes it every 30 minutes (`updatePeriodMillis` in
 * `res/xml/gita_widget_info.xml`, the shortest period the platform allows; Doze
 * may delay it). Each wake-up moves to a new verse only once the interval chosen
 * on the app's Gita widget page has passed. The ↻ button shows a new verse at
 * once, and tapping the verse opens the app. Theme and which parts of the verse
 * show come from [GitaWidgetPrefs]. [AndroidGitaWidgetController] does the drawing.
 */
class GitaWidgetProvider :
    AppWidgetProvider(),
    KoinComponent {
    private val widget: AndroidGitaWidgetController by inject()

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        refresh(appWidgetIds, Advance.IF_DUE)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT) refresh(widgetIds(context), Advance.ALWAYS)
    }

    private fun refresh(appWidgetIds: IntArray, advance: Advance) {
        if (appWidgetIds.isNotEmpty()) runAsync { widget.redraw(advance, appWidgetIds) }
    }

    /** Whether a redraw moves on to a new verse. */
    enum class Advance { IF_DUE, ALWAYS }

    companion object {
        private const val ACTION_NEXT = "com.shivavashi.prana.widget.GITA_NEXT"

        fun widgetIds(context: Context): IntArray = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, GitaWidgetProvider::class.java))

        /** The widget's views for [sloka] with [settings]. */
        internal fun views(context: Context, sloka: Sloka?, settings: GitaWidgetSettings): RemoteViews =
            RemoteViews(context.packageName, R.layout.widget_gita).apply {
                if (sloka != null) {
                    val title = if (settings.showReference) {
                        context.getString(R.string.gita_widget_reference, sloka.reference)
                    } else {
                        context.getString(R.string.gita_widget_title)
                    }
                    setTextViewText(R.id.gita_reference, title)
                    setText(R.id.gita_text, sloka.translation, settings.showTranslation)
                    setText(R.id.gita_explanation, sloka.explanation, settings.showExplanation)
                    setText(R.id.gita_meanings, sloka.wordMeanings, settings.showWordMeanings)
                }
                applyTheme(context, settings.theme)
                setOnClickPendingIntent(R.id.gita_root, openAppIntent(context))
                setOnClickPendingIntent(R.id.gita_next, nextIntent(context))
            }

        private fun RemoteViews.setText(viewId: Int, text: String, shown: Boolean) {
            val visible = shown && text.isNotBlank()
            setViewVisibility(viewId, if (visible) View.VISIBLE else View.GONE)
            if (visible) setTextViewText(viewId, text)
        }

        /**
         * [WidgetTheme.SYSTEM] keeps the layout's own colours, which follow the
         * phone's night mode; Light and Dark pin them.
         */
        private fun RemoteViews.applyTheme(context: Context, theme: WidgetTheme) {
            val palette = when (theme) {
                WidgetTheme.SYSTEM -> return
                WidgetTheme.LIGHT -> Palette(
                    R.drawable.widget_gita_background_light,
                    R.color.gita_widget_text_light,
                    R.color.gita_widget_accent_light,
                )
                WidgetTheme.DARK -> Palette(
                    R.drawable.widget_gita_background_dark,
                    R.color.gita_widget_text_dark,
                    R.color.gita_widget_accent_dark,
                )
            }
            val text = ContextCompat.getColor(context, palette.text)
            val accent = ContextCompat.getColor(context, palette.accent)
            setInt(R.id.gita_root, "setBackgroundResource", palette.background)
            listOf(R.id.gita_text, R.id.gita_explanation, R.id.gita_meanings).forEach { setTextColor(it, text) }
            setTextColor(R.id.gita_reference, accent)
            setInt(R.id.gita_next, "setColorFilter", accent)
        }

        private class Palette(val background: Int, val text: Int, val accent: Int)

        private fun nextIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, GitaWidgetProvider::class.java).setAction(ACTION_NEXT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
