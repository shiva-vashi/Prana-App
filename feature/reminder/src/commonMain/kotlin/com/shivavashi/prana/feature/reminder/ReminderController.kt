package com.shivavashi.prana.feature.reminder

/**
 * Shows the reminders. Each platform binds its own: Android's lives in the app shell, iOS's here. Both follow the
 * saved reminders by themselves, so nothing has to tell them about a change.
 */
interface ReminderController {
    /** Whether the phone lets the app show reminders now; the user can change it at any time in settings. */
    suspend fun isAllowed(): Boolean

    /** Whether they come on time. If not, the phone can hold them back; the user can change it in settings. */
    fun isExact(): Boolean

    /** Opens the phone's settings where the user can change [isExact]. */
    fun openExactSettings()

    /** Whether a reminder for a sankalpa is left out on days when everything is ticked already. */
    val skipsKeptDays: Boolean

    /** Whether repeating reminders run out, a day or more ahead, unless the app is opened now and then. */
    val limitsRepeats: Boolean
}
