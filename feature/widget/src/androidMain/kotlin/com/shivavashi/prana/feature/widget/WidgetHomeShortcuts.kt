package com.shivavashi.prana.feature.widget

import android.content.Context
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.edit
import com.shivavashi.prana.common.flow.retryLater
import com.shivavashi.prana.common.logging.AppLogger
import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.load
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import org.json.JSONArray

/** Home's shortcuts now, for [WidgetSettingsActivity]. The app binds it, because features don't know each other. */
fun interface HomeShortcutsSource {
    fun observe(): Flow<List<AppShortcut>>
}

/** One of Home's shortcuts as a widget shows it, its name in the app's language. */
internal data class HomeButton(val id: String, val icon: ImageVector, val name: String)

/**
 * A copy of Home's shortcuts, because Android can ask for a widget at any time and doesn't wait for the database.
 * Empty while no widget shows them.
 */
internal class WidgetHomeShortcuts(context: Context) {
    private val preferences = context.getSharedPreferences("widget_home_shortcuts", Context.MODE_PRIVATE)

    var buttons: List<HomeButton>
        get() {
            val saved = JSONArray(preferences.getString(KEY, null) ?: return emptyList())
            return List(saved.length()) { index ->
                val button = saved.getJSONArray(index)
                // An earlier version saved an emoji. The star stays only until the app copies them again.
                val icon = PageIcons.named(button.getString(1)) ?: PageIcons.Shortcuts
                HomeButton(button.getString(0), icon, button.getString(2))
            }
        }
        set(value) = preferences.edit {
            val all = value.map { JSONArray(listOf(it.id, it.icon.name, it.name)) }
            putString(KEY, JSONArray(all).toString())
        }

    private companion object {
        const val KEY = "buttons"
    }
}

/**
 * Keeps the widgets the same as Home's [shortcuts] until it is cancelled. Reads them only while a widget shows them,
 * so that counting costs nothing more without one. A failure goes to the [logger], and it starts again a little later.
 */
@OptIn(ExperimentalCoroutinesApi::class)
suspend fun ShortcutsWidget.Companion.followHomeShortcuts(
    context: Context,
    shortcuts: Flow<List<AppShortcut>>,
    logger: AppLogger,
) {
    val copy = WidgetHomeShortcuts(context)
    val shown = WidgetChoices(context).observeHomeShortcutsShown()
        .flatMapLatest { if (it) shortcuts else flowOf(emptyList()) }
    combine(shown, languages) { now, _ -> now }.onEach { now ->
        val buttons = now.map { HomeButton(it.id, it.icon, it.homeName.load()) }
        if (buttons != copy.buttons) {
            copy.buttons = buttons
            refresh(context)
        }
    }.retryLater { error -> logger.error("Widget", "Keeping the widget in step failed", error) }.collect()
}
