package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.BreathRepository
import com.shivavashi.prana.model.BreathChoices

/** What was last chosen for breathing; null before the first choice. */
class GetBreathChoicesUseCase(private val repository: BreathRepository) {
    suspend operator fun invoke(): BreathChoices? = repository.choices()
}

class SaveBreathChoicesUseCase(private val repository: BreathRepository) {
    suspend operator fun invoke(choices: BreathChoices): Outcome<Unit> = repository.saveChoices(choices)
}
