package com.shivavashi.prana.feature.sankalpa

import com.shivavashi.prana.model.MAX_GROUP_TARGET
import com.shivavashi.prana.model.MAX_VOW_DATE_DAYS
import com.shivavashi.prana.model.MAX_VOW_DAYS
import com.shivavashi.prana.model.MAX_VOW_MONTHS
import com.shivavashi.prana.model.MAX_VOW_WEEKS
import com.shivavashi.prana.model.VOW_LENGTHS
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowTarget
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.serialization.Serializable

/** How often, on the new sankalpa page, with the [lengths] that are one tap away. */
enum class RhythmChoice(val lengths: List<Int>, val maxLength: Int) {
    DAY(VOW_LENGTHS, MAX_VOW_DAYS),
    WEEK(listOf(8, 16, 52), MAX_VOW_WEEKS),
    MONTH(listOf(3, 6, 12), MAX_VOW_MONTHS),

    /** Its length is up to the last day. */
    DATE(emptyList(), MAX_VOW_DATE_DAYS),
}

/** When a new vow is to be kept. What belongs to another [choice] stays, in case the user comes back to it. */
@Serializable
data class VowTerms(
    val choice: RhythmChoice = RhythmChoice.DAY,
    /** Not empty once [RhythmChoice.WEEK] was chosen. */
    val weekdays: Set<DayOfWeek> = emptySet(),
    val hasMonthDay: Boolean = false,
    /** As typed: digits only, can be empty. */
    val monthDay: String = "",
    val hasTarget: Boolean = false,
    val amount: String = "",
    /** What the amount is of, such as verses. */
    val unit: String = "",
    val countsJapa: Boolean = false,
    /** Null is the day it is saved. */
    val firstDay: LocalDate? = null,
    val lastDay: LocalDate? = null,
) {
    val monthDayNumber: Int? get() = monthDay.toIntOrNull()?.takeIf { it in 1..MAX_MONTH_DAY }
    val amountNumber: Int? get() = amount.toIntOrNull()?.takeIf { it in 1..MAX_GROUP_TARGET }

    /** It has a number to reach instead of actions. */
    val isNumber: Boolean get() = choice == RhythmChoice.DATE && hasTarget

    fun startDay(today: LocalDate): LocalDate = firstDay?.takeIf { it > today } ?: today

    /** The days up to the last one, or null without one. */
    fun daysFrom(start: LocalDate): Int? =
        lastDay?.let { start.daysUntil(it) + 1 }?.takeIf { it in 1..MAX_VOW_DATE_DAYS }

    /** Null until everything for it is filled in. */
    fun toRhythm(): VowRhythm? = when (choice) {
        RhythmChoice.DAY -> VowRhythm.Daily
        RhythmChoice.WEEK -> weekdays.takeIf { it.isNotEmpty() }?.let(VowRhythm::Weekly)
        RhythmChoice.MONTH -> if (hasMonthDay) monthDayNumber?.let(VowRhythm::Monthly) else VowRhythm.Monthly(null)
        RhythmChoice.DATE -> if (hasTarget) {
            amountNumber?.let { VowRhythm.Once(VowTarget(it, countsJapa)) }
        } else {
            VowRhythm.Once()
        }
    }
}

const val MAX_MONTH_DAY = 31
