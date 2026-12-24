package com.shivavashi.prana.model

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** How often a vow asks for its actions. */
sealed interface VowRhythm {
    /** The longest [Vow.length] it can have. */
    val maxLength: Int

    data object Daily : VowRhythm {
        override val maxLength = MAX_VOW_DAYS
    }

    /** On each of [days], which is never empty, of every week. */
    data class Weekly(val days: Set<DayOfWeek>) : VowRhythm {
        override val maxLength get() = MAX_VOW_WEEKS
    }

    /** On the [day] of every month, or its last day if it is shorter; null is any one day of the month. */
    data class Monthly(val day: Int?) : VowRhythm {
        override val maxLength get() = MAX_VOW_MONTHS
    }

    /** Once, on any day up to the last. With a [target] it is a number to reach by then instead. */
    data class Once(val target: VowTarget? = null) : VowRhythm {
        override val maxLength get() = MAX_VOW_DATE_DAYS
    }
}

/** A number to reach, at most [MAX_GROUP_TARGET]. */
data class VowTarget(
    val amount: Int,
    /** What the user adds, in their own word, such as "verses". Null is japa, which counts by itself. */
    val unit: String?,
) {
    /** All japa of the vow's days counts for it; otherwise the user adds the number. */
    val countsJapa: Boolean get() = unit == null
}

/** The longest a weekly vow can be, in weeks. */
const val MAX_VOW_WEEKS = 52

/** The longest a monthly vow can be, in months. */
const val MAX_VOW_MONTHS = 60

/** The most days up to the date of a vow with one. */
const val MAX_VOW_DATE_DAYS = 3_650

/** The days, from [first] to [last], in which every action of a vow is to be done once. Often a single day. */
data class VowTurn(val first: LocalDate, val last: LocalDate) {
    operator fun contains(day: LocalDate): Boolean = day in first..last
}

/** How many turns the vow has. */
val Vow.turnCount: Int
    get() = when (rhythm) {
        VowRhythm.Daily, is VowRhythm.Monthly -> length
        is VowRhythm.Weekly -> length * rhythm.days.size
        is VowRhythm.Once -> 1
    }

/** The turn at [index], from 0, if the first day of the vow is [from]. */
internal fun Vow.turnAt(index: Int, from: LocalDate): VowTurn = when (rhythm) {
    VowRhythm.Daily -> from.plus(index, DateTimeUnit.DAY).asTurn()
    is VowRhythm.Weekly -> {
        // Weeks begin on the weekday of the first day, so each has all the chosen days.
        val offsets = rhythm.days.map { (it.ordinal - from.dayOfWeek.ordinal).mod(DAYS_PER_WEEK) }.sorted()
        from.plus(index / offsets.size * DAYS_PER_WEEK + offsets[index % offsets.size], DateTimeUnit.DAY).asTurn()
    }
    is VowRhythm.Monthly -> if (rhythm.day == null) {
        val month = from.monthAfter(index)
        VowTurn(maxOf(from, month), month.lastOfMonth())
    } else {
        val skipped = if (from.monthAfter(0).atDay(rhythm.day) < from) 1 else 0
        from.monthAfter(index + skipped).atDay(rhythm.day).asTurn()
    }
    is VowRhythm.Once -> VowTurn(from, from.plus(length - 1, DateTimeUnit.DAY))
}

private fun LocalDate.asTurn() = VowTurn(this, this)

/** The first day of the month that is [months] later. */
private fun LocalDate.monthAfter(months: Int) = LocalDate(year, month, 1).plus(months, DateTimeUnit.MONTH)

private fun LocalDate.lastOfMonth() = monthAfter(1).minus(1, DateTimeUnit.DAY)

private fun LocalDate.atDay(day: Int) = LocalDate(year, month, minOf(day, lastOfMonth().day))

private const val DAYS_PER_WEEK = 7
