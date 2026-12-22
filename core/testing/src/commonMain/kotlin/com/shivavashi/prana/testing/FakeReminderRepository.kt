package com.shivavashi.prana.testing

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.ReminderRepository
import com.shivavashi.prana.model.Reminder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory [ReminderRepository]. */
class FakeReminderRepository(initial: Reminder = Reminder()) : ReminderRepository {

    var failWrites: Boolean = false
    val saved = MutableStateFlow(initial)

    override fun observe(): Flow<Reminder> = saved

    override suspend fun save(reminder: Reminder): Outcome<Unit> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        saved.value = reminder
        return Outcome.Success(Unit)
    }
}
