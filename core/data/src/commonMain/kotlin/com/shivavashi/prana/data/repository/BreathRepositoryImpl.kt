package com.shivavashi.prana.data.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.BreathEntity
import com.shivavashi.prana.database.BreathQueries
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.repository.BreathRepository
import com.shivavashi.prana.model.BreathChoices

/** [BreathRepository] over a table with one row. */
class BreathRepositoryImpl(database: PranaDatabase, private val storage: StorageAccess) : BreathRepository {

    private val breath = database.breathQueries

    // The page has its own usual choices, so a failed read is no more to the user than no choices yet.
    override suspend fun choices(): BreathChoices? {
        val saved = storage.catching {
            breath.selectChoices().executeAsOneOrNull()?.toDomain()
        }
        return (saved as? Outcome.Success)?.value
    }

    override suspend fun saveChoices(choices: BreathChoices): Outcome<Unit> = storage.catching { breath.save(choices) }
}

internal fun BreathEntity.toDomain() = BreathChoices(pattern, boxSeconds.toInt(), omSeconds.toInt(), minutes)

internal fun BreathQueries.save(choices: BreathChoices) {
    saveChoices(
        pattern = choices.pattern,
        boxSeconds = choices.boxSeconds.toLong(),
        omSeconds = choices.omSeconds.toLong(),
        minutes = choices.minutes,
    )
}
