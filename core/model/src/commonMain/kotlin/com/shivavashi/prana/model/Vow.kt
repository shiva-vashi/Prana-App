package com.shivavashi.prana.model

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** The traditional lengths in days, offered as quick choices. */
val VOW_LENGTHS: List<Int> = listOf(21, 40, 108)

/** The longest a vow can be, in days. */
const val MAX_VOW_DAYS = 365

/** The largest daily amount a vow can ask for. */
const val MAX_VOW_AMOUNT = 100_000

enum class VowStatus {
    ACTIVE,

    /** Reached its last day with at least one day kept. */
    COMPLETED,

    /** Ended early, or not kept on any day. */
    ENDED,
}

/** A sankalpa: at least [dailyAmount] japa of one count or group every day, for [lengthDays] days. */
data class Vow(
    val id: Long,
    /** 0 when the vow follows a group. */
    val countId: Long,
    /** The count's title, or the group's name, when the vow was made, for when it is deleted. */
    val countTitle: String,
    /** The user's own words; can be empty. */
    val intention: String,
    val dailyAmount: Int,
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
    /** The group whose counts add up to the daily amount; null when the vow follows one count. */
    val groupId: Long? = null,
) {
    val source: JapaSource get() = groupId?.let(JapaSource::OfGroup) ?: JapaSource.OfCount(countId)
}

/** How far an active vow has come. */
data class VowProgress(
    /** Settled days in order, true for a kept one. Only since the last restart, if misses restart the vow. */
    val marks: List<Boolean>,
    /** Every missed day; with [Vow.restartOnMiss], how often the vow started again. */
    val missedDays: Int,
    val todayAmount: Int,
    val isTodayKept: Boolean,
    /** 1 to the vow's length. */
    val dayNumber: Int,
    /** The day the vow ends if no more restarts come. */
    val lastDay: LocalDate,
    /** Every day has passed or been kept. */
    val isFinished: Boolean,
) {
    val keptDays: Int get() = marks.count { it }
}

/**
 * Works out [vow]'s progress from the net japa per local day in [amounts].
 *
 * Today counts as kept as soon as its amount is reached, and as missed only once it is over. "Today" is
 * wherever the user is now: after travelling west a day can come twice and be kept the second time, and
 * after travelling east a skipped day is missed.
 */
fun vowProgress(vow: Vow, amounts: Map<LocalDate, Int>, today: LocalDate): VowProgress {
    val marks = mutableListOf<Boolean>()
    var runStart = vow.startDay
    var missed = 0
    var day = vow.startDay
    fun isKept(on: LocalDate) = (amounts[on] ?: 0) >= vow.dailyAmount
    fun isSettled(on: LocalDate) = on < today || on == today && isKept(on)
    while (marks.size < vow.lengthDays && isSettled(day)) {
        val next = day.plus(1, DateTimeUnit.DAY)
        if (isKept(day)) {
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
    val isTodayKept = isKept(today) && today >= vow.startDay
    val isFinished = marks.size == vow.lengthDays
    return VowProgress(
        marks = marks,
        missedDays = missed,
        todayAmount = amounts[today] ?: 0,
        isTodayKept = isTodayKept,
        dayNumber = if (isTodayKept || isFinished) marks.size.coerceAtLeast(1) else marks.size + 1,
        lastDay = runStart.plus(vow.lengthDays - 1, DateTimeUnit.DAY),
        isFinished = isFinished,
    )
}

/** Japa that can still be added to [counts] before all of them lock; null if one has no goal. */
fun japaLeft(counts: List<Count>): Long? =
    if (counts.any { it.remaining == null }) null else counts.sumOf { it.remaining?.toLong() ?: 0 }

/** Whether [counts] would lock at their goals before a vow with them could be kept on every day. */
fun locksBeforeVowEnds(counts: List<Count>, dailyAmount: Int, lengthDays: Int): Boolean {
    val left = japaLeft(counts) ?: return false
    return left < dailyAmount.toLong() * lengthDays
}
