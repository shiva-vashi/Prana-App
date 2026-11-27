package com.shivavashi.prana.domain.usecase

import app.cash.turbine.test
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.testing.FakeCounterRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CounterUseCasesTest {

    private val repository = FakeCounterRepository()

    @Test
    fun incrementRaisesTodayCount() = runTest {
        val increment = IncrementCountUseCase(repository)
        val observeToday = ObserveTodayUseCase(repository)

        observeToday().test {
            assertEquals(0, awaitItem().count)
            assertTrue(increment() is Outcome.Success)
            assertEquals(1, awaitItem().count)
        }
    }

    @Test
    fun resetReturnsCountToZero() = runTest {
        IncrementCountUseCase(repository).invoke()
        val reset = ResetCountUseCase(repository)

        assertTrue(reset() is Outcome.Success)
        ObserveTodayUseCase(repository).invoke().test {
            assertEquals(0, awaitItem().count)
        }
    }

    @Test
    fun incrementReturnsFailureWhenStorageFails() = runTest {
        repository.failWrites = true
        assertTrue(IncrementCountUseCase(repository).invoke() is Outcome.Failure)
    }
}
