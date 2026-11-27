package com.shivavashi.prana.testing

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CounterRepository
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
    private val today: LocalDate = LocalDate(2026, 11, 27),
) : CounterRepository {

    var failWrites: Boolean = false

    private val todayState = MutableStateFlow(JapaSession(today, count = 0))
    private val historyState = MutableStateFlow(emptyList<JapaSession>())

    override fun observeToday(): Flow<JapaSession> = todayState.asStateFlow()

    override fun observeHistory(): Flow<List<JapaSession>> = historyState.asStateFlow()

    override suspend fun increment(): Outcome<Unit> = mutate { it.copy(count = it.count + 1) }

    override suspend fun reset(): Outcome<Unit> = mutate { it.copy(count = 0) }

    private inline fun mutate(transform: (JapaSession) -> JapaSession): Outcome<Unit> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        todayState.value = transform(todayState.value)
        historyState.value = listOf(todayState.value)
        return Outcome.Success(Unit)
    }
}
