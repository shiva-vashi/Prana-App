package com.shivavashi.prana.feature.widget

import kotlinx.coroutines.flow.StateFlow

/**
 * The platform side of the Bhagavad Gita widget. Android supplies it (the app
 * shell binds it in Koin); a platform without a home-screen widget binds none,
 * and the app then hides the widget page.
 */
interface GitaWidgetController {

    /** The saved settings, updated whenever they change. */
    val settings: StateFlow<GitaWidgetSettings>

    /** Applies [change] to the newest [settings], saves them and redraws every placed widget. */
    suspend fun updateSettings(change: (GitaWidgetSettings) -> GitaWidgetSettings)

    /** The verse the widget shows now, picking one if none has been shown yet. */
    suspend fun currentVerse(): GitaVerse?

    /** Moves the widget on to a new verse and returns it. */
    suspend fun nextVerse(): GitaVerse?

    /** True when the launcher can add the widget from inside the app. */
    fun canAddToHomeScreen(): Boolean

    /** True when at least one widget is already on the home screen. */
    fun isOnHomeScreen(): Boolean

    /** Asks the launcher to add the widget; false if it can't. */
    fun requestAddToHomeScreen(): Boolean
}
