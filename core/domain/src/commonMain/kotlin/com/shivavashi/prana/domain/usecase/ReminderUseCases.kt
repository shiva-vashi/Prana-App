package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.ReminderRepository
import com.shivavashi.prana.model.Reminder
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowProgress
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.vowProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** A reminder with the sankalpa it is for, if that is still active. */
data class ReminderItem(val reminder: Reminder, val vow: Vow?, private val progress: VowProgress?) {
    /** Its sankalpa has ended or was removed, so it has nothing left to remind of. */
    val isOver: Boolean get() = reminder.vowId != null && (progress == null || progress.isFinished)

    /** It is on and will still come. */
    val isActive: Boolean get() = reminder.isOn && !isOver

    /** Its sankalpa asks for nothing more today: all is ticked, or it is not a day for it. */
    val isKeptToday: Boolean get() = progress != null && (progress.todayTurn == null || progress.isTodayKept)
}

class ObserveRemindersUseCase(
    private val reminders: ReminderRepository,
    private val vows: VowUseCases,
    private val currentDay: CurrentDay,
    private val today: TodayProvider,
) {
    /**
     * Comes again at midnight while the app is open. The date itself is asked for each time, because reminders are
     * also read in the background, where [CurrentDay] stands still.
     */
    operator fun invoke(): Flow<List<ReminderItem>> =
        combine(reminders.observe(), vows.observe(), currentDay.day) { list, all, _ -> items(list, all) }

    private fun items(list: List<Reminder>, all: List<Vow>) = list.map { reminder ->
        val vow = all.find { it.id == reminder.vowId && it.status == VowStatus.ACTIVE }
        ReminderItem(reminder, vow, vow?.let { vowProgress(it, today.today()) })
    }
}

class SaveReminderUseCase(private val repository: ReminderRepository) {
    suspend operator fun invoke(reminder: Reminder): Outcome<Long> = repository.save(reminder)
}

class DeleteReminderUseCase(private val repository: ReminderRepository) {
    suspend operator fun invoke(id: Long): Outcome<Unit> = repository.delete(id)
}

/**
 * The first moment after [now] when [reminder] is due by clocks in [zone].
 *
 * Exactly at its time it is a later one, so a reminder that has just been shown isn't scheduled again.
 * When clocks go forward over its time, it is that much later that day (2:30 becomes 3:30). When they go
 * back and the time comes twice, it is the first one only.
 */
fun nextReminder(now: Instant, reminder: Reminder, zone: TimeZone): Instant {
    val today = now.toLocalDateTime(zone).date
    // A week from today is the answer when today's times have passed and no other day is chosen.
    return (0..DAYS_PER_WEEK).asSequence()
        .map { today.plus(it, DateTimeUnit.DAY) }
        .filter { it.dayOfWeek in reminder.days }
        .firstNotNullOf { day -> reminder.minutes.map { day.atMinute(it, zone) }.filter { it > now }.minOrNull() }
}

/**
 * Whether it is too late to show [reminder] now: a repeating one keeps to its hours even if the phone held
 * its last alarm back.
 */
fun isPastItsHours(reminder: Reminder, now: Instant, zone: TimeZone): Boolean {
    val repeat = reminder.repeat ?: return false
    val time = now.toLocalDateTime(zone).time
    val late = time.toSecondOfDay() - repeat.until.toSecondOfDay()
    return time < reminder.time || late > GRACE_MINUTES * SECONDS_PER_MINUTE
}

private fun LocalDate.atMinute(minute: Int, zone: TimeZone): Instant =
    atTime(LocalTime.fromSecondOfDay(minute * SECONDS_PER_MINUTE)).toInstant(zone)

/** Android delivers no alarm more exactly than this. */
private const val GRACE_MINUTES = 10
private const val DAYS_PER_WEEK = 7
private const val SECONDS_PER_MINUTE = 60
