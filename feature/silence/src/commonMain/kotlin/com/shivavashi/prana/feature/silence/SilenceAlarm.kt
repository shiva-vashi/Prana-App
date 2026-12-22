package com.shivavashi.prana.feature.silence

import kotlin.time.Instant

/** The bell at the end of a silence. Each platform binds its own: Android's lives in the app shell, iOS's here. */
interface SilenceAlarm {
    /** Whether the phone lets the app show notifications, which carry the bell while the app isn't open. */
    suspend fun isAllowed(): Boolean

    /** Whether the phone lets the bell ring on time while it is locked. */
    fun isExact(): Boolean

    /** Opens the phone's settings where the user can change [isExact]. */
    fun openExactSettings()

    /** Rings at [at] even if the app isn't running then, in place of any bell set before. */
    suspend fun schedule(at: Instant)

    /** Rings now, until [stop]. Does nothing if it rings already. */
    suspend fun ring()

    /** Silences the bell, and takes back one that is still to come. */
    suspend fun stop()
}
