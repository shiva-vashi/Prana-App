package com.shivavashi.prana.testing

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.ReminderRepository
import com.shivavashi.prana.model.Reminder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory [ReminderRepository]. */
class FakeReminderRepository(vararg initial: Reminder) : ReminderRepository {

    var failWrites: Boolean = false
    val saved = MutableStateFlow(initial.toList())

    override fun observe(): Flow<List<Reminder>> = saved

    override suspend fun save(reminder: Reminder): Outcome<Long> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        val id = if (reminder.id == 0L) (saved.value.maxOfOrNull { it.id } ?: 0) + 1 else reminder.id
        val others = saved.value.filterNot { it.id == id }
        saved.value = (others + reminder.copy(id = id)).sortedWith(compareBy({ it.time }, { it.id }))
        return Outcome.Success(id)
    }

    override suspend fun delete(id: Long): Outcome<Unit> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        saved.value = saved.value.filterNot { it.id == id }
        return Outcome.Success(Unit)
    }
}
