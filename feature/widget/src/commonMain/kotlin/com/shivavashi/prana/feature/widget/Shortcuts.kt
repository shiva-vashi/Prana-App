package com.shivavashi.prana.feature.widget

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the app can be asked to open from outside, such as from the widget. */
sealed interface WidgetTarget

/**
 * The sections that can be opened from outside the app, such as from the widget. In the order of Home's tiles.
 * Backup files hold these names, so they can never change.
 */
enum class Shortcut : WidgetTarget { JAPA, SANKALPA, BREATHE, SILENCE, LOTUS }

/**
 * The id of the shortcut on Home that opens the same page, which `AppNavigationTest` checks. Null for Breathe: each of
 * its shortcuts opens one rhythm.
 */
val Shortcut.homeShortcutId: String?
    get() = when (this) {
        Shortcut.JAPA -> "japa"
        Shortcut.SANKALPA -> "sankalpa"
        Shortcut.BREATHE -> null
        Shortcut.SILENCE -> "silence"
        Shortcut.LOTUS -> "lotus"
    }

/** Whether one of Home's shortcuts, with these [homeIds], opens the same page. */
internal fun Shortcut.isCoveredBy(homeIds: Set<String>): Boolean = homeShortcutId in homeIds

/** One of the shortcuts on Home, by its id there. */
data class HomeShortcut(val id: String) : WidgetTarget

/**
 * The shortcut the app was opened with, waiting for the app to go there.
 * One instance for the app: the platform's entry point offers, the navigation reads.
 */
class IncomingShortcuts {
    private val _pending = MutableStateFlow<WidgetTarget?>(null)
    val pending: StateFlow<WidgetTarget?> = _pending.asStateFlow()

    fun offer(shortcut: WidgetTarget) {
        _pending.value = shortcut
    }

    /** Leaves a newer one waiting, which can come while [shortcut] is being opened. */
    fun consume(shortcut: WidgetTarget) {
        _pending.compareAndSet(shortcut, null)
    }
}
