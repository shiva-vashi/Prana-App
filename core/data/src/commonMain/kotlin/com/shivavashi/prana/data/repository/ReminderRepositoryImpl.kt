package com.shivavashi.prana.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.database.ReminderEntity
import com.shivavashi.prana.domain.repository.ReminderRepository
import com.shivavashi.prana.model.Reminder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalTime

/** [ReminderRepository] over its own table, which backup and restore never touch. */
class ReminderRepositoryImpl(database: PranaDatabase, private val dispatchers: DispatcherProvider) :
    ReminderRepository {

    private val reminders = database.reminderQueries

    override fun observe(): Flow<Reminder> = reminders.selectReminder()
        .asFlow()
        .mapToOneOrNull(dispatchers.io)
        .map { it?.toDomain() ?: Reminder() }

    override suspend fun save(reminder: Reminder): Outcome<Unit> = withContext(dispatchers.io) {
        @Suppress("TooGenericExceptionCaught")
        try {
            val minuteOfDay = reminder.time.hour * MINUTES_PER_HOUR + reminder.time.minute
            reminders.upsertReminder(reminder.isOn.toLong(), minuteOfDay.toLong())
            Outcome.Success(Unit)
        } catch (error: Exception) {
            Outcome.Failure(AppError.Storage(error))
        }
    }

    private fun ReminderEntity.toDomain(): Reminder {
        val minutes = minuteOfDay.toInt()
        return Reminder(isOn != 0L, LocalTime(minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR))
    }

    private companion object {
        const val MINUTES_PER_HOUR = 60
    }
}
