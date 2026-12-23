package com.shivavashi.prana.feature.widget

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The sections that can be opened from outside the app, such as from the widget. In the order of Home's tiles. */
enum class Shortcut { JAPA, SANKALPA, BREATHE, SILENCE, LOTUS }

/**
 * The shortcut the app was opened with, waiting for the app to go there.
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
