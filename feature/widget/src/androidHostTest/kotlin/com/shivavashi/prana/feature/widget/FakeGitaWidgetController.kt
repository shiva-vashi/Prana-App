package com.shivavashi.prana.feature.widget

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** In-memory controller: verses come from [verses] in order, settings are kept in a flow. */
class FakeGitaWidgetController(
    private val verses: List<GitaVerse> = listOf(
        GitaVerse(2, 47, "You have a right to your actions.", "On duty.", "karmaṇi — in action"),
        GitaVerse(18, 66, "Abandon all varieties of dharma.", "Surrender.", "sarva — all"),
    ),
    var canAdd: Boolean = true,
    var addAccepted: Boolean = true,
    var onHomeScreen: Boolean = false,
) : GitaWidgetController {

    private val state = MutableStateFlow(GitaWidgetSettings())
    private var index = 0

    /** Thrown by every read and save while set. */
    var failure: Exception? = null
    var addRequests = 0
        private set

    override val settings: StateFlow<GitaWidgetSettings> = state

    override suspend fun updateSettings(change: (GitaWidgetSettings) -> GitaWidgetSettings) {
        state.value = change(state.value)
        failure?.let { throw it }
    }

    override suspend fun currentVerse(): GitaVerse? {
        failure?.let { throw it }
        return verses.getOrNull(index)
    }

    override suspend fun nextVerse(): GitaVerse? {
        failure?.let { throw it }
        index = (index + 1) % verses.size
        return verses.getOrNull(index)
    }

    override fun canAddToHomeScreen(): Boolean = canAdd

    override fun isOnHomeScreen(): Boolean = onHomeScreen

    override fun requestAddToHomeScreen(): Boolean {
        addRequests++
        if (addAccepted) onHomeScreen = true
        return addAccepted
    }
}
