package com.shivavashi.prana.model

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

/** The most reminders a phone can have. iOS keeps 64 notifications for an app, and each day of each one takes one. */
const val MAX_REMINDERS = 8

/** The gaps a repeating reminder can have. Phones hold back anything more frequent, to save battery. */
val REPEAT_MINUTES: IntRange = 10..12 * 60

/** Shown again every [everyMinutes] (one of [REPEAT_MINUTES]) up to [until], which is on the same day. */
data class ReminderRepeat(val everyMinutes: Int, val until: LocalTime) {
    companion object {
        /** Every hour until the evening, or until just before midnight if [from] is later than that. */
        fun startingAt(from: LocalTime) = ReminderRepeat(everyMinutes = 60, until = lastFor(from))

        /** An until that is never before [from]. */
        fun lastFor(from: LocalTime) = if (from <= EVENING) EVENING else LocalTime(hour = 23, minute = 59)

        private val EVENING = LocalTime(hour = 21, minute = 0)
    }
}

/** A reminder: when it is shown, in local time, and what for. Belongs to the phone, not to a backup. */
data class Reminder(
    /** 0 until it is saved. */
    val id: Long = 0,
    val isOn: Boolean = true,
    /** With [repeat], the first time of the day. */
    val time: LocalTime = DEFAULT_TIME,
    /** Never empty. */
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    /** The sankalpa it is for, or null for japa in general. */
    val vowId: Long? = null,
    /** Null when it comes once a day. */
    val repeat: ReminderRepeat? = null,
) {
    /** Every time of one day, in minutes since midnight. None is after the repeat's end, so none is at night. */
    val minutes: List<Int>
        get() {
            val first = time.minuteOfDay
            if (repeat == null) return listOf(first)
            return (first..repeat.until.minuteOfDay step repeat.everyMinutes).toList()
        }

    /** Moves the first time. A repeat that would end before it gets a new end. */
    fun startingAt(first: LocalTime) = copy(
        time = first,
        repeat = repeat?.let { if (it.until < first) it.copy(until = ReminderRepeat.lastFor(first)) else it },
    )

    companion object {
        val DEFAULT_TIME = LocalTime(hour = 6, minute = 0)
    }
}

private val LocalTime.minuteOfDay: Int get() = toSecondOfDay() / 60
