package com.shivavashi.prana.feature.widget

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.shivavashi.prana.model.WidgetButtons
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * What one widget shows: Home's shortcuts if it [hasHomeShortcuts], and then a button for each of [sections], in
 * their order.
 */
internal data class WidgetChoice(val sections: List<Shortcut>, val hasHomeShortcuts: Boolean = false) {
    val isEmpty: Boolean get() = sections.isEmpty() && !hasHomeShortcuts
}

/**
 * The choice for each placed widget, by widget id. Prana's backup files hold them without the ids, which differ between
 * phones. What a restore couldn't give to a placed widget waits here for the next one that the user adds.
 * A name that this version doesn't know is kept, but not shown.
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

    /** The choices of the widgets with these [ids], in the order of the ids, for a backup. */
    fun saved(ids: IntArray): List<WidgetButtons> = ids.sorted().map { id ->
        val names = namesIn(preferences.all[id.toString()]).ifEmpty { DEFAULT.names().split(' ') }
        WidgetButtons(names - HOME_SHORTCUTS, HOME_SHORTCUTS in names)
    }

    /**
     * Gives [saved], in order, to the widgets with [placedIds], and keeps the rest for [takeRestored] in place of an
     * earlier rest. While there is a rest, every placed widget has a choice, so only new ones take from it.
     */
    fun restore(saved: List<WidgetButtons>, placedIds: () -> IntArray) = synchronized(restoring) {
        val choices = saved.map { names(it.sections - HOME_SHORTCUTS, it.hasHomeShortcuts) }
        give(choices, placedIds().sorted())
    }

    /** Gives those of [ids] that have no choice yet, because they are new, what the last restore left over. */
    fun takeRestored(ids: IntArray) = synchronized(restoring) {
        val rest = preferences.getString(REST, null)?.split('\n').orEmpty()
        val new = ids.sorted().filterNot { preferences.contains(it.toString()) }
        if (rest.isNotEmpty() && new.isNotEmpty()) give(rest, new)
    }

    /** In one edit, so that no choice is lost or used twice. */
    private fun give(choices: List<String>, ids: List<Int>) = preferences.edit {
        ids.zip(choices).forEach { (id, choice) -> putString(id.toString(), choice) }
        val rest = choices.drop(ids.size)
        if (rest.isEmpty()) remove(REST) else putString(REST, rest.joinToString("\n"))
    }

    /** Whether any widget shows Home's shortcuts, now and after every change. */
    fun observeHomeShortcutsShown(): Flow<Boolean> = callbackFlow {
        fun send() = trySend((preferences.all - REST).values.any { HOME_SHORTCUTS in namesIn(it) })
        // Kept in a variable: the preferences hold it only weakly.
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> send() }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        send()
        awaitClose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }.conflate().distinctUntilChanged()

    private fun WidgetChoice.names(): String = names(sections.map { it.name }, hasHomeShortcuts)

    private fun names(sections: List<String>, hasHomeShortcuts: Boolean): String =
        (sections + listOfNotNull(HOME_SHORTCUTS.takeIf { hasHomeShortcuts })).joinToString(" ")

    /** The names in a [saved] value. Before the sections had an order it was a set, shown in the order of Home. */
    private fun namesIn(saved: Any?): List<String> = when (saved) {
        is String -> saved.split(' ').filter { it.isNotEmpty() }
        is Set<*> -> (Shortcut.entries.map { it.name } + HOME_SHORTCUTS).filter { it in saved }
        else -> emptyList()
    }

    companion object {
        val DEFAULT = WidgetChoice(listOf(Shortcut.JAPA, Shortcut.BREATHE, Shortcut.SILENCE))

        /** Beside the names of [Shortcut]. */
        private const val HOME_SHORTCUTS = "HOME_SHORTCUTS"

        /** Beside the widget ids: what the last restore left over, one choice on each line. */
        private const val REST = "restored"

        /** A widget can be added while a backup is restored on another thread. */
        private val restoring = Any()
    }
}
