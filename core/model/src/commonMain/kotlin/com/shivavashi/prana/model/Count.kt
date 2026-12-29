package com.shivavashi.prana.model

import kotlin.time.Instant

/** Beads in one mala: every 108 japa complete one. */
const val MALA_BEADS = 108

/** How the counter screen is laid out. */
enum class CounterViewMode { BIG_PLUS, BIG_MINUS, CLASSIC }

/**
 * One named count. Only [done] is stored; Big Minus shows `goal - done`,
 * which goes negative once the goal is passed. Counting never stops at [goal].
 *
 * [view], [sound] and [haptics] are per-count overrides; null means "use the
 * global default" from [CounterSettings].
 */
data class Count(
    val id: Long,
    val title: String,
    val done: Int,
    val goal: Int?,
    val startedAt: Instant,
    val view: CounterViewMode? = null,
    val sound: Boolean? = null,
    val haptics: Boolean? = null,
    /** When the count was locked: its goal was reached and the user went back to the list. */
    val completedAt: Instant? = null,
) {
    /** Locked: no more counting, correcting or resetting, until its goal is raised or its group is reset. */
    val isCompleted: Boolean get() = completedAt != null

    val isGoalReached: Boolean get() = goal != null && done >= goal

    /** Progress toward the goal, 0f..1f; 0 when there is no goal. */
    val progress: Float
        get() = if (goal != null && goal > 0) (done.toFloat() / goal).coerceIn(0f, 1f) else 0f

    /** What's left for Big Minus; negative once past the goal. Null without a goal. */
    val remaining: Int? get() = goal?.let { it - done }

    /** Whole malas in [done]. */
    val malas: Int get() = done / MALA_BEADS

    /** Beads done in the current mala, 0..107; 0 right after one is completed. */
    val beads: Int get() = done % MALA_BEADS

    fun effectiveView(settings: CounterSettings): CounterViewMode = view ?: settings.defaultView
    fun effectiveSound(settings: CounterSettings): Boolean = sound ?: settings.sound
    fun effectiveHaptics(settings: CounterSettings): Boolean = haptics ?: settings.haptics
}

/**
 * A count the user deleted, as it was, which can be brought back with its days and groups. Without [deletedAt] it was
 * deleted before its name and goal were kept: its title is empty, and its number is only what its days add up to.
 */
data class DeletedCount(val count: Count, val deletedAt: Instant?) {
    val hasName: Boolean get() = deletedAt != null
}

/** What one count sets for itself. A null [goal] is no goal; any other null means "use the global default". */
data class CountSettings(val goal: Int?, val view: CounterViewMode?, val sound: Boolean?, val haptics: Boolean?)

enum class SortField { COUNT, STARTED, TITLE }

/** App appearance: follow the phone, or force light / night mode. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class SortOption(val field: SortField = SortField.STARTED, val descending: Boolean = true)

/** Global defaults, plus the remembered list sort. */
data class CounterSettings(
    val defaultView: CounterViewMode = CounterViewMode.BIG_PLUS,
    val sound: Boolean = true,
    val haptics: Boolean = true,
    val sort: SortOption = SortOption(),
    val theme: ThemeMode = ThemeMode.SYSTEM,
    /** Keep the screen awake while an unlocked count's counter is open. */
    val keepScreenOn: Boolean = true,
    /** Show the chosen shortcuts at the top of Home. */
    val showShortcuts: Boolean = true,
    /** Show the button for eyes-closed counting on the counters. */
    val showEyesClosed: Boolean = true,
)

/** Sorts counts by [option]; ties fall back to newest first. */
fun List<Count>.sortedBy(option: SortOption): List<Count> {
    val base: Comparator<Count> = when (option.field) {
        SortField.COUNT -> compareBy { it.done }
        SortField.STARTED -> compareBy { it.startedAt }
        SortField.TITLE -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
    }
    val ordered = if (option.descending) base.reversed() else base
    return sortedWith(ordered.thenByDescending { it.id })
}
