package com.shivavashi.prana.data.repository

import com.shivavashi.prana.model.Vow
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
    /** [actions] are the stored ones, where a target has its unit. */
    fun toRhythm(actions: List<String>): VowRhythm = when (name) {
        RhythmName.DAILY -> VowRhythm.Daily
        // It can't be without a day; every day is the nearest to that.
        RhythmName.WEEKLY -> if (weekdays.isEmpty()) VowRhythm.Daily else VowRhythm.Weekly(weekdays)
        RhythmName.MONTHLY -> VowRhythm.Monthly(monthDay)
        RhythmName.ONCE -> VowRhythm.Once(target?.let { VowTarget(it, if (countsJapa) null else actions.first()) })
    }
}

internal fun VowRhythm.toColumns(): RhythmColumns = when (this) {
    VowRhythm.Daily -> RhythmColumns(RhythmName.DAILY)
    is VowRhythm.Weekly -> RhythmColumns(RhythmName.WEEKLY, weekdays = days)
    is VowRhythm.Monthly -> RhythmColumns(RhythmName.MONTHLY, monthDay = day)
    is VowRhythm.Once ->
        RhythmColumns(RhythmName.ONCE, target = target?.amount, countsJapa = target?.countsJapa == true)
}

/** The actions as tables and files have them. A target has none, so its unit is there as the only one. */
internal val Vow.storedActions: List<String> get() = target?.let { listOf(it.unit ?: JAPA) } ?: actions

/** What is to be ticked of the [stored] actions. */
internal fun VowRhythm.actionsFrom(stored: List<String>): List<String> =
    if (this is VowRhythm.Once && target != null) emptyList() else stored

/** Stands for the unit of a target that counts japa. Files must have one action, so it can't be left out. */
private const val JAPA = "japa"

/** Days of the week as one number, with a bit for each. */
internal fun Set<DayOfWeek>.toBits(): Long = sumOf { it.bit }.toLong()

internal fun weekdaysOf(bits: Long): Set<DayOfWeek> = DayOfWeek.entries.filter { bits.toInt() and it.bit != 0 }.toSet()

private val DayOfWeek.bit: Int get() = 1 shl ordinal
