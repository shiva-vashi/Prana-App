package com.shivavashi.prana.model

/** What can be erased, each on its own, in the order of the page. */
enum class CleanupPart {
    /** With the groups. Their japa stays in the history. */
    COUNTS,

    /** Those that could still be brought back. Their japa stays in the history. */
    DELETED_COUNTS,

    /** The japa of each day. Counts, the pond and active sankalpas keep their numbers. */
    JAPA_HISTORY,
    SANKALPAS,
    SILENCE,

    /** Its flowers. The lamps belong to [SANKALPAS]. */
    LOTUS,
    REMINDERS,

    /** With Home's shortcuts, the widgets' buttons, the choices for breathing and the crash report. */
    SETTINGS,
}

/** How much there is of each [CleanupPart]. */
data class CleanupAmounts(
    val counts: Int = 0,
    val groups: Int = 0,
    val deletedCounts: Int = 0,
    val days: Int = 0,
    val sankalpas: Int = 0,
    val silences: Int = 0,
    /** The japa of the pond. */
    val lotusJapa: Long = 0,
    val reminders: Int = 0,
)
