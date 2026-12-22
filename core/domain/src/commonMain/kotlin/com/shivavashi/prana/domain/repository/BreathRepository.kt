package com.shivavashi.prana.domain.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.BreathChoices

interface BreathRepository {
    /** Null before the first choice. */
    suspend fun choices(): BreathChoices?

    suspend fun saveChoices(choices: BreathChoices): Outcome<Unit>
}
