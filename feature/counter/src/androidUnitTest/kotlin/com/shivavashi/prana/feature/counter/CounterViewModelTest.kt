package com.shivavashi.prana.feature.counter

import app.cash.turbine.test
import com.shivavashi.prana.domain.usecase.IncrementCountUseCase
import com.shivavashi.prana.domain.usecase.ObserveHistoryUseCase
import com.shivavashi.prana.domain.usecase.ObserveTodayUseCase
import com.shivavashi.prana.domain.usecase.ResetCountUseCase
import com.shivavashi.prana.testing.FakeCounterRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CounterViewModelTest {

    private val repository = FakeCounterRepository()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = CounterViewModel(
        ObserveTodayUseCase(repository),
        ObserveHistoryUseCase(repository),
        IncrementCountUseCase(repository),
        ResetCountUseCase(repository),
    )

    @Test
    fun incrementIntentRaisesTodayCount() = runTest {
        val vm = viewModel()
        vm.state.test {
            assertEquals(0, awaitItem().todayCount)
            vm.onIntent(CounterIntent.Increment)
            assertEquals(1, awaitItem().todayCount)
        }
    }

    @Test
    fun resetAsksForConfirmationThenZeroes() = runTest {
        val vm = viewModel()
        vm.onIntent(CounterIntent.Increment)
        vm.state.test {
            assertEquals(1, awaitItem().todayCount)
            vm.onIntent(CounterIntent.Reset)
            assertTrue(awaitItem().showResetConfirm)
            vm.onIntent(CounterIntent.ConfirmReset)
            assertFalse(awaitItem().showResetConfirm)
            assertEquals(0, awaitItem().todayCount)
        }
    }

    @Test
    fun dismissingResetKeepsCount() = runTest {
        val vm = viewModel()
        vm.onIntent(CounterIntent.Increment)
        vm.state.test {
            assertEquals(1, awaitItem().todayCount)
            vm.onIntent(CounterIntent.Reset)
            assertTrue(awaitItem().showResetConfirm)
            vm.onIntent(CounterIntent.DismissReset)
            val dismissed = awaitItem()
            assertFalse(dismissed.showResetConfirm)
            assertEquals(1, dismissed.todayCount)
        }
    }

    @Test
    fun storageFailureSurfacesError() = runTest {
        repository.failWrites = true
        val vm = viewModel()
        vm.state.test {
            assertEquals(0, awaitItem().todayCount)
            vm.onIntent(CounterIntent.Increment)
            assertEquals(UiError.Storage, awaitItem().error)
        }
    }
}
