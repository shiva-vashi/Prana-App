package com.shivavashi.prana.feature.counter.groups

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Group share links the app was opened with, waiting for the list screen to import them.
 * One instance for the app: the platform's entry point offers, the screens read.
 */
class IncomingGroupLinks {
    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending.asStateFlow()

    fun offer(link: String) {
        _pending.value = link
    }

    fun consume() {
        _pending.value = null
    }
}
