package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CounterRepository
import com.shivavashi.prana.model.JapaSession
import kotlinx.coroutines.flow.Flow

/**
 * One action per use case (Section 7). They are thin today, but keep the
 * presentation layer depending on intentions, not on the repository directly.
 */
class ObserveTodayUseCase(private val repository: CounterRepository) {
    operator fun invoke(): Flow<JapaSession> = repository.observeToday()
}

class ObserveHistoryUseCase(private val repository: CounterRepository) {
    operator fun invoke(): Flow<List<JapaSession>> = repository.observeHistory()
}

class IncrementCountUseCase(private val repository: CounterRepository) {
    suspend operator fun invoke(): Outcome<Unit> = repository.increment()
}

class ResetCountUseCase(private val repository: CounterRepository) {
    suspend operator fun invoke(): Outcome<Unit> = repository.reset()
}
