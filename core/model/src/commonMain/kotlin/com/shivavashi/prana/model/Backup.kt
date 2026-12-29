package com.shivavashi.prana.model

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** Japa done by one count on one local day. A [countId] of 0 stands for counts that are gone for good. */
data class DailyCount(val countId: Long, val day: LocalDate, val amount: Int)

/**
 * The buttons of one widget on the phone's home screen: Home's shortcuts if it [hasHomeShortcuts], and [sections] by
 * their names in `:feature:widget`, in order. A name can be unknown here, from another version of the app.
 * [homeShortcutsAt] is how many of [sections] come before Home's shortcuts; 0 without them.
 */
data class WidgetButtons(val sections: List<String>, val hasHomeShortcuts: Boolean, val homeShortcutsAt: Int = 0)

/** Everything a backup file holds. The reminders are left out. */
data class BackupData(
    val createdAt: Instant,
    val counts: List<Count>,
    val groups: List<CountGroup>,
    val members: List<GroupMember>,
    val daily: List<DailyCount>,
    val settings: CounterSettings,
    val vows: List<Vow> = emptyList(),
    /** Japa of deleted counts that isn't in [daily], because it came from a file before version 13. */
    val lotusCarried: Long = 0,
    /** What the user added to the lotus pond by editing its total; negative if they lowered it. */
    val lotusAdded: Long = 0,
    /** Saved sittings only; one that is running or waits for its form is left out. */
    val silence: List<SilenceSession> = emptyList(),
    /** What was last chosen on the Breathe page, or null if nothing was. */
    val breath: BreathChoices? = null,
    /** The one of [counts] last counted on, for Home's "Last count", if there is one. */
    val lastCountedId: Long? = null,
    /** The ids of the shortcuts on Home, in order, or null if none were ever chosen. */
    val shortcuts: List<String>? = null,
    /** One for each placed widget, in a fixed order. Empty also if the file has none or the phone has no widgets. */
    val widgets: List<WidgetButtons> = emptyList(),
    /** Their days and memberships are in [daily] and [members]. */
    val deletedCounts: List<DeletedCount> = emptyList(),
)

/** Why a picked file can't be restored. */
enum class BackupRejection { TOO_LARGE, INVALID, NEWER_VERSION }

/** The result of checking a picked file. Nothing has been written yet. */
sealed interface BackupReadResult {
    data class Ready(val data: BackupData) : BackupReadResult
    data class Rejected(val reason: BackupRejection) : BackupReadResult
}

/** Largest backup file the app reads. */
const val MAX_BACKUP_BYTES: Int = 20 * 1024 * 1024

/** Most widgets in a backup file, far more than anyone has. */
const val MAX_BACKUP_WIDGETS: Int = 100
