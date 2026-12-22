package com.shivavashi.prana.testing

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.BreathRepository
import com.shivavashi.prana.model.BreathChoices

/** In-memory [BreathRepository]; tests read and set [saved]. */
class FakeBreathRepository(var saved: BreathChoices? = null) : BreathRepository {

    override suspend fun choices(): BreathChoices? = saved

    override suspend fun saveChoices(choices: BreathChoices): Outcome<Unit> {
        saved = choices
        return Outcome.Success(Unit)
    }
}
