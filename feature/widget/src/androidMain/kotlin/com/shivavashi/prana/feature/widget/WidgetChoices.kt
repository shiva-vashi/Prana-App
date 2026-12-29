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
 * What one widget shows: a button for each of [sections], in their order, and Home's shortcuts if it
 * [hasHomeShortcuts], after the first [homeShortcutsAt] of them.
 */
data class WidgetChoice(
    val sections: List<Shortcut>,
    val hasHomeShortcuts: Boolean = false,
    val homeShortcutsAt: Int = 0,
) {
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
        fun List<String>.sections() = mapNotNull { name -> Shortcut.entries.find { it.name == name } }
        val hasHome = HOME_HERE in names
        val before = if (hasHome) names.takeWhile { it != HOME_HERE }.sections().size else 0
        val choice = WidgetChoice(names.sections(), hasHome, before)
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
        WidgetButtons(names - HOME_HERE, HOME_HERE in names, names.indexOf(HOME_HERE).coerceAtLeast(0))
    }

    /**
     * Gives [saved], in order, to the widgets with [placedIds], and keeps the rest for [takeRestored] in place of an
     * earlier rest. While there is a rest, every placed widget has a choice, so only new ones take from it.
     */
    fun restore(saved: List<WidgetButtons>, placedIds: () -> IntArray) = synchronized(restoring) {
        val choices = saved.map { widget ->
            // A section can't be named like Home's shortcuts, which would turn them on.
            val (before, after) = widget.sections.withIndex().partition { it.index < widget.homeShortcutsAt }
                .toList().map { part -> part.map { it.value } - setOf(HOME_HERE, HOME_FIRST) }
            names(before + after, widget.hasHomeShortcuts, before.size)
        }
        give(choices, placedIds().sorted())
    }

    /** Forgets every choice, and what the last restore left over. */
    fun reset() = synchronized(restoring) {
        // One by one, because before Android 11 a clear() isn't told to those who follow the choices.
        preferences.edit { preferences.all.keys.forEach { remove(it) } }
    }

    /** Gives those of [ids] that have no choice yet, because they are new, what the last restore left over. */
    fun takeRestored(ids: IntArray) = synchronized(restoring) {
        val rest = preferences.getString(REST, null)?.split('\n').orEmpty()
        val new = ids.sorted().filterNot { preferences.contains(it.toString()) }
        if (rest.isNotEmpty() && new.isNotEmpty()) give(rest, new)
    }

    /** In one edit, so that no choice is lost or used twice. */
    fun give(choices: List<String>, ids: List<Int>) = preferences.edit {
        ids.zip(choices).forEach { (id, choice) -> putString(id.toString(), choice) }
        val rest = choices.drop(ids.size)
        if (rest.isEmpty()) remove(REST) else putString(REST, rest.joinToString("\n"))
    }

    /** Whether any widget shows Home's shortcuts, now and after every change. */
    fun observeHomeShortcutsShown(): Flow<Boolean> = callbackFlow {
        fun send() = trySend((preferences.all - REST).values.any { HOME_HERE in namesIn(it) })
        // Kept in a variable: the preferences hold it only weakly.
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> send() }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        send()
        awaitClose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }.conflate().distinctUntilChanged()

    fun WidgetChoice.names(): String = names(sections.map { it.name }, hasHomeShortcuts, homeShortcutsAt)

    fun names(sections: List<String>, hasHomeShortcuts: Boolean, at: Int): String = if (hasHomeShortcuts) {
        (sections.take(at) + HOME_HERE + sections.drop(at)).joinToString(" ")
    } else {
        sections.joinToString(" ")
    }

    /**
     * The names in a [saved] value, with [HOME_HERE] in the place of Home's shortcuts. Before the sections had an
     * order it was a set, shown in the order of Home.
     */
    fun namesIn(saved: Any?): List<String> {
        val names = when (saved) {
            is String -> saved.split(' ').filter { it.isNotEmpty() }
            is Set<*> -> (Shortcut.entries.map { it.name } + HOME_FIRST).filter { it in saved }
            else -> emptyList()
        }
        return if (HOME_FIRST in names) listOf(HOME_HERE) + (names - HOME_FIRST) else names
    }

    companion object {
        val DEFAULT = WidgetChoice(listOf(Shortcut.JAPA, Shortcut.BREATHE, Shortcut.SILENCE))

        /** Among the names of [Shortcut], in the place of Home's shortcuts. */
        private const val HOME_HERE = "HOME_SHORTCUTS_HERE"

        /** As saved before Home's shortcuts could be moved: at the end of the names, but they came first. */
        private const val HOME_FIRST = "HOME_SHORTCUTS"

        /** Beside the widget ids: what the last restore left over, one choice on each line. */
        private const val REST = "restored"

        /** A widget can be added while a backup is restored on another thread. */
        private val restoring = Any()
    }
}
