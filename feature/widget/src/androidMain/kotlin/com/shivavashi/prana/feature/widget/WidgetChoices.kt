package com.shivavashi.prana.feature.widget

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * What one widget shows: a button for each of [sections], in their order, and a row with Home's shortcuts if it
 * [hasHomeShortcuts].
 */
internal data class WidgetChoice(val sections: List<Shortcut>, val hasHomeShortcuts: Boolean = false) {
    val isEmpty: Boolean get() = sections.isEmpty() && !hasHomeShortcuts
}

/**
 * The choice for each placed widget, by widget id.
 * They belong to the phone, so Prana's backup files leave them out.
 */
internal class WidgetChoices(context: Context) {
    private val preferences = context.getSharedPreferences("widget_shortcuts", Context.MODE_PRIVATE)

    /** Never empty: [DEFAULT] for a widget that has no choice yet. */
    operator fun get(id: Int): WidgetChoice {
        val names = namesIn(preferences.all[id.toString()])
        val sections = names.mapNotNull { name -> Shortcut.entries.find { it.name == name } }
        val choice = WidgetChoice(sections, HOME_SHORTCUTS in names)
        return if (choice.isEmpty) DEFAULT else choice
    }

    operator fun set(id: Int, choice: WidgetChoice) = preferences.edit {
        putString(id.toString(), choice.names())
    }

    fun remove(ids: IntArray) = preferences.edit { ids.forEach { remove(it.toString()) } }

    /** Gives each of [newIds] the choice of the old id at the same place. An id can be both old and new. */
    fun move(oldIds: IntArray, newIds: IntArray) {
        val moved = newIds.zip(oldIds.map { get(it) })
        preferences.edit {
            oldIds.forEach { remove(it.toString()) }
            moved.forEach { (id, choice) -> putString(id.toString(), choice.names()) }
        }
    }

    /** Whether any widget shows Home's shortcuts, now and after every change. */
    fun observeHomeShortcutsShown(): Flow<Boolean> = callbackFlow {
        fun send() = trySend(preferences.all.values.any { HOME_SHORTCUTS in namesIn(it) })
        // Kept in a variable: the preferences hold it only weakly.
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> send() }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        send()
        awaitClose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }.conflate().distinctUntilChanged()

    private fun WidgetChoice.names(): String =
        (sections.map { it.name } + listOfNotNull(HOME_SHORTCUTS.takeIf { hasHomeShortcuts })).joinToString(" ")

    /** The names in a [saved] value. Before the sections had an order it was a set, shown in the order of Home. */
    private fun namesIn(saved: Any?): List<String> = when (saved) {
        is String -> saved.split(' ')
        is Set<*> -> (Shortcut.entries.map { it.name } + HOME_SHORTCUTS).filter { it in saved }
        else -> emptyList()
    }

    companion object {
        val DEFAULT = WidgetChoice(listOf(Shortcut.JAPA, Shortcut.BREATHE, Shortcut.SILENCE))

        /** Beside the names of [Shortcut]. */
        private const val HOME_SHORTCUTS = "HOME_SHORTCUTS"
    }
}
