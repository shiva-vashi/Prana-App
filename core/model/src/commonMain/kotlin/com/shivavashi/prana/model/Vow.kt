package com.shivavashi.prana.model

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** The traditional lengths in days, offered as quick choices. */
val VOW_LENGTHS: List<Int> = listOf(21, 40, 108)

/** The longest a vow can be, in days. */
const val MAX_VOW_DAYS = 365

/** The most actions a vow can ask for every day. */
const val MAX_VOW_ACTIONS = 10

enum class VowStatus {
    ACTIVE,

    /** Reached its last day with at least one day kept. */
    COMPLETED,

    /** Ended early, or not kept on any day. */
    ENDED,
}

/** A sankalpa: every one of [actions] done and ticked by the user every day, for [lengthDays] days. */
data class Vow(
    val id: Long,
    val name: String,
    /** The user's own words; can be empty. */
    val intention: String,
    /** What to do every day, in the user's order; never empty and never changed. */
    val actions: List<String>,
    val lengthDays: Int,
    val startDay: LocalDate,
    /** The traditional rule: a missed day starts the vow again from day 1. */
    val restartOnMiss: Boolean,
    val status: VowStatus = VowStatus.ACTIVE,
    /** The last day of a vow that isn't active any more; null while it is. */
    val closedDay: LocalDate? = null,
    /** The result of a vow that isn't active any more; see [VowProgress]. */
    val keptDays: Int = 0,
    val missedDays: Int = 0,
    /** The ticked actions of each day, as positions in [actions]. */
    val done: Map<LocalDate, Set<Int>> = emptyMap(),
) {
    /** Every action of [day] is ticked. */
    fun isKept(day: LocalDate): Boolean = done[day].orEmpty().containsAll(actions.indices.toList())
}

/** How far an active vow has come. */
data class VowProgress(
    /** Settled days in order, true for a kept one. Only since the last restart, if misses restart the vow. */
    val marks: List<Boolean>,
    /** Every missed day; with [Vow.restartOnMiss], how often the vow started again. */
    val missedDays: Int,
    val isTodayKept: Boolean,
    /** 1 to the vow's length. */
    val dayNumber: Int,
    /** The day the vow ends if no more restarts come. */
    val lastDay: LocalDate,
    /** Every day has passed or been kept. */
    val isFinished: Boolean,
    /** The days whose actions can still be ticked, newest first: today and yesterday, as far as the vow has them. */
    val openDays: List<LocalDate>,
    /** It is finished, and no tick could still make it better. */
    val isSettled: Boolean,
) {
    val keptDays: Int get() = marks.count { it }
}

/**
 * Works out [vow]'s progress from its ticks.
 *
 * Today counts as kept as soon as everything is ticked, and as missed only once it is over. Yesterday counts
 * as missed too, but can still be ticked, which puts it right again. "Today" is wherever the user is now:
 * after travelling west a day can come twice and be kept the second time, and after travelling east a
 * skipped day is missed.
 */
fun vowProgress(vow: Vow, today: LocalDate): VowProgress {
    val marks = mutableListOf<Boolean>()
    var runStart = vow.startDay
    var missed = 0
    var day = vow.startDay
    fun isSettled(on: LocalDate) = on < today || on == today && vow.isKept(on)
    while (marks.size < vow.lengthDays && isSettled(day)) {
        val next = day.plus(1, DateTimeUnit.DAY)
        if (vow.isKept(day)) {
            marks += true
        } else {
            missed++
            if (vow.restartOnMiss) {
                marks.clear()
                runStart = next
            } else {
                marks += false
            }
        }
        day = next
    }
    val isTodayKept = vow.isKept(today) && today >= vow.startDay
    val isFinished = marks.size == vow.lengthDays
    val lastDay = runStart.plus(vow.lengthDays - 1, DateTimeUnit.DAY)
    val openDays = listOf(today, today.minus(1, DateTimeUnit.DAY)).filter { it in vow.startDay..lastDay }
    return VowProgress(
        marks = marks,
        missedDays = missed,
        isTodayKept = isTodayKept,
        dayNumber = if (isTodayKept || isFinished) marks.size.coerceAtLeast(1) else marks.size + 1,
        lastDay = lastDay,
        isFinished = isFinished,
        openDays = openDays,
        isSettled = isFinished && openDays.all(vow::isKept),
    )
}
