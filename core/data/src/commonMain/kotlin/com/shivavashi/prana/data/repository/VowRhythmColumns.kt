package com.shivavashi.prana.data.repository

import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowTarget
import kotlinx.datetime.DayOfWeek

/** The names of the rhythms in the database and in backup files. They can never change. */
internal enum class RhythmName { DAILY, WEEKLY, MONTHLY, ONCE }

/** A [VowRhythm] in separate values, as tables and files have it. Those that another rhythm uses are empty. */
internal data class RhythmColumns(
    val name: RhythmName,
    val weekdays: Set<DayOfWeek> = emptySet(),
    val monthDay: Int? = null,
    val target: Int? = null,
    val countsJapa: Boolean = false,
) {
    fun toRhythm(): VowRhythm = when (name) {
        RhythmName.DAILY -> VowRhythm.Daily
        // It can't be without a day; every day is the nearest to that.
        RhythmName.WEEKLY -> if (weekdays.isEmpty()) VowRhythm.Daily else VowRhythm.Weekly(weekdays)
        RhythmName.MONTHLY -> VowRhythm.Monthly(monthDay)
        RhythmName.ONCE -> VowRhythm.Once(target?.let { VowTarget(it, countsJapa) })
    }
}

internal fun VowRhythm.toColumns(): RhythmColumns = when (this) {
    VowRhythm.Daily -> RhythmColumns(RhythmName.DAILY)
    is VowRhythm.Weekly -> RhythmColumns(RhythmName.WEEKLY, weekdays = days)
    is VowRhythm.Monthly -> RhythmColumns(RhythmName.MONTHLY, monthDay = day)
    is VowRhythm.Once ->
        RhythmColumns(RhythmName.ONCE, target = target?.amount, countsJapa = target?.countsJapa == true)
}

/** Days of the week as one number, with a bit for each. */
internal fun Set<DayOfWeek>.toBits(): Long = sumOf { it.bit }.toLong()

internal fun weekdaysOf(bits: Long): Set<DayOfWeek> = DayOfWeek.entries.filter { bits.toInt() and it.bit != 0 }.toSet()

private val DayOfWeek.bit: Int get() = 1 shl ordinal
