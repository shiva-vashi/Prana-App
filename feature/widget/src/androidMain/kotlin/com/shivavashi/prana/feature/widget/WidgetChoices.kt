package com.shivavashi.prana.feature.widget

import android.content.Context
import androidx.core.content.edit

/**
 * The sections each placed widget shows, by widget id.
 * They belong to the phone, so Prana's backup files leave them out.
 */
internal class WidgetChoices(context: Context) {
    private val preferences = context.getSharedPreferences("widget_shortcuts", Context.MODE_PRIVATE)

    /** Never empty: [DEFAULT] for a widget that has no choice yet. */
    operator fun get(id: Int): Set<Shortcut> {
        val names = preferences.getStringSet(id.toString(), null).orEmpty()
        return Shortcut.entries.filter { it.name in names }.toSet().ifEmpty { DEFAULT }
    }

    operator fun set(id: Int, shortcuts: Set<Shortcut>) = preferences.edit {
        putStringSet(id.toString(), shortcuts.names())
    }

    fun remove(ids: IntArray) = preferences.edit { ids.forEach { remove(it.toString()) } }

    /** Gives each of [newIds] the choice of the old id at the same place. An id can be both old and new. */
    fun move(oldIds: IntArray, newIds: IntArray) {
        val moved = newIds.zip(oldIds.map { get(it) })
        preferences.edit {
            oldIds.forEach { remove(it.toString()) }
            moved.forEach { (id, shortcuts) -> putStringSet(id.toString(), shortcuts.names()) }
        }
    }

    private fun Set<Shortcut>.names() = map { it.name }.toSet()

    companion object {
        val DEFAULT = setOf(Shortcut.JAPA, Shortcut.BREATHE, Shortcut.SILENCE)
    }
}
