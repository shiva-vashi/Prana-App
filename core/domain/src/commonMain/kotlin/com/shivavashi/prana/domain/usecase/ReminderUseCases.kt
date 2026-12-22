package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.ReminderRepository
import com.shivavashi.prana.model.Reminder
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

class ObserveReminderUseCase(private val repository: ReminderRepository) {
    operator fun invoke(): Flow<Reminder> = repository.observe()
}

class SaveReminderUseCase(private val repository: ReminderRepository) {
    suspend operator fun invoke(reminder: Reminder): Outcome<Unit> = repository.save(reminder)
}

/**
 * The first moment after [now] when clocks in [zone] show [time].
 *
 * Exactly at [time] it is the next day, so a reminder that has just been shown isn't scheduled again.
 * When clocks go forward over [time], it is that much later that day (2:30 becomes 3:30). When they go
 * back and [time] comes twice, it is the first one only.
 */
fun nextReminder(now: Instant, time: LocalTime, zone: TimeZone): Instant {
    val today = now.toLocalDateTime(zone).date
    val candidate = today.atTime(time).toInstant(zone)
    return if (candidate > now) candidate else today.plus(1, DateTimeUnit.DAY).atTime(time).toInstant(zone)
}
