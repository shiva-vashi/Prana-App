package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CounterRepository
import com.shivavashi.prana.model.Goal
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

class ObserveGoalUseCase(private val repository: CounterRepository) {
    operator fun invoke(): Flow<Goal> = repository.observeGoal()
}

class IncrementCountUseCase(private val repository: CounterRepository) {
    suspend operator fun invoke(): Outcome<Unit> = repository.increment()
}

class DecrementCountUseCase(private val repository: CounterRepository) {
    suspend operator fun invoke(): Outcome<Unit> = repository.decrement()
}

class ResetCountUseCase(private val repository: CounterRepository) {
    suspend operator fun invoke(): Outcome<Unit> = repository.reset()
}

class SetCountUseCase(private val repository: CounterRepository) {
    suspend operator fun invoke(count: Int): Outcome<Unit> = repository.setCount(count)
}

class SetGoalUseCase(private val repository: CounterRepository) {
    suspend operator fun invoke(dailyTarget: Int, totalDays: Int): Outcome<Unit> =
        repository.setGoal(dailyTarget, totalDays)
}
