package com.shivavashi.prana.data.repository

import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.repository.BreathRepository
import com.shivavashi.prana.model.BreathChoices
import kotlinx.coroutines.withContext

/** [BreathRepository] over a table with one row. */
class BreathRepositoryImpl(database: PranaDatabase, private val dispatchers: DispatcherProvider) : BreathRepository {

    private val breath = database.breathQueries

    override suspend fun choices(): BreathChoices? = withContext(dispatchers.io) {
        breath.selectChoices().executeAsOneOrNull()?.let {
            BreathChoices(it.pattern, it.boxSeconds.toInt(), it.omSeconds.toInt(), it.minutes)
        }
    }

    override suspend fun saveChoices(choices: BreathChoices): Outcome<Unit> = withContext(dispatchers.io) {
        @Suppress("TooGenericExceptionCaught")
        try {
            breath.saveChoices(
                pattern = choices.pattern,
                boxSeconds = choices.boxSeconds.toLong(),
                omSeconds = choices.omSeconds.toLong(),
                minutes = choices.minutes,
            )
            Outcome.Success(Unit)
        } catch (error: Exception) {
            Outcome.Failure(AppError.Storage(error))
        }
    }
}
