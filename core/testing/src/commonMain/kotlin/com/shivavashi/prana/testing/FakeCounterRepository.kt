package com.shivavashi.prana.testing

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CounterRepository
import com.shivavashi.prana.model.Goal
import com.shivavashi.prana.model.JapaSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.LocalDate

/**
 * In-memory [CounterRepository] for tests — a real fake that implements the
 * interface, not a mock (Section 9). Set [failWrites] to exercise error paths.
 */
class FakeCounterRepository(
    today: LocalDate = LocalDate(2026, 11, 27),
) : CounterRepository {

    var failWrites: Boolean = false

    private val todayState = MutableStateFlow(JapaSession(today, count = 0))
    private val historyState = MutableStateFlow(emptyList<JapaSession>())
    private val goalState = MutableStateFlow(Goal())

    override fun observeToday(): Flow<JapaSession> = todayState.asStateFlow()

    override fun observeHistory(): Flow<List<JapaSession>> = historyState.asStateFlow()

    override fun observeGoal(): Flow<Goal> = goalState.asStateFlow()

    override suspend fun increment(): Outcome<Unit> = mutate {
        if (it.count >= goalState.value.dailyTarget) it else it.copy(count = it.count + 1)
    }

    override suspend fun decrement(): Outcome<Unit> = mutate {
        if (it.count <= 0) it else it.copy(count = it.count - 1)
    }

    override suspend fun reset(): Outcome<Unit> = mutate { it.copy(count = 0) }

    override suspend fun setCount(count: Int): Outcome<Unit> = mutate {
        it.copy(count = count.coerceIn(0, goalState.value.dailyTarget))
    }

    override suspend fun setGoal(dailyTarget: Int, totalDays: Int): Outcome<Unit> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        goalState.value = Goal(dailyTarget, totalDays)
        return Outcome.Success(Unit)
    }

    private inline fun mutate(transform: (JapaSession) -> JapaSession): Outcome<Unit> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        todayState.value = transform(todayState.value)
        historyState.value = listOf(todayState.value)
        return Outcome.Success(Unit)
    }
}
