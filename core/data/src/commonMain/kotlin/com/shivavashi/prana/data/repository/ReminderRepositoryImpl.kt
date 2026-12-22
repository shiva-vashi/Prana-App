package com.shivavashi.prana.data.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.database.ReminderEntity
import com.shivavashi.prana.domain.repository.ReminderRepository
import com.shivavashi.prana.model.Reminder
import com.shivavashi.prana.model.ReminderRepeat
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

/** [ReminderRepository] over its own table, which backups leave out. */
class ReminderRepositoryImpl(private val database: PranaDatabase, private val storage: StorageAccess) :
    ReminderRepository {

    private val reminders = database.reminderQueries

    override fun observe(): Flow<List<Reminder>> = storage.observeList(reminders.selectReminders()) { it.toDomain() }

    override suspend fun save(reminder: Reminder): Outcome<Long> = storage.catching {
        val row = reminder.toEntity()
        reminders.transactionWithResult {
            if (row.id == 0L) {
                with(row) {
                    reminders.insertReminder(isOn, minuteOfDay, days, vowId, everyMinutes, untilMinuteOfDay)
                }
                database.japaCountQueries.lastInsertId().executeAsOne()
            } else {
                with(row) {
                    reminders.updateReminder(isOn, minuteOfDay, days, vowId, everyMinutes, untilMinuteOfDay, id)
                }
                row.id
            }
        }
    }

    override suspend fun delete(id: Long): Outcome<Unit> = storage.catching { reminders.deleteReminder(id) }

    private fun Reminder.toEntity() = ReminderEntity(
        id = id,
        isOn = isOn.toLong(),
        minuteOfDay = time.minuteOfDay,
        days = days.sumOf { it.bit }.toLong(),
        vowId = vowId,
        everyMinutes = repeat?.everyMinutes?.toLong(),
        untilMinuteOfDay = repeat?.until?.minuteOfDay,
    )

    private fun ReminderEntity.toDomain(): Reminder {
        val every = everyMinutes
        val until = untilMinuteOfDay
        return Reminder(
            id = id,
            isOn = isOn != 0L,
            time = minuteOfDay.toTime(),
            days = DayOfWeek.entries.filter { days.toInt() and it.bit != 0 }.toSet(),
            vowId = vowId,
            repeat = if (every == null || until == null) null else ReminderRepeat(every.toInt(), until.toTime()),
        )
    }

    private val LocalTime.minuteOfDay: Long get() = (hour * MINUTES_PER_HOUR + minute).toLong()

    private fun Long.toTime() = LocalTime(toInt() / MINUTES_PER_HOUR, toInt() % MINUTES_PER_HOUR)

    private val DayOfWeek.bit: Int get() = 1 shl ordinal

    private companion object {
        const val MINUTES_PER_HOUR = 60
    }
}
