package com.shivavashi.prana

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The sections that can be opened from outside the app, such as from the widget. */
enum class Shortcut { JAPA, SILENCE, BREATHE }

/**
 * The shortcut the app was opened with, waiting for `AppNavHost` to go there.
 * One instance for the app: the platform's entry point offers, the navigation reads.
 */
class IncomingShortcuts {
    private val _pending = MutableStateFlow<Shortcut?>(null)
    val pending: StateFlow<Shortcut?> = _pending.asStateFlow()

    fun offer(shortcut: Shortcut) {
        _pending.value = shortcut
    }

    fun consume() {
        _pending.value = null
    }
}
