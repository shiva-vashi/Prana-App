package com.shivavashi.prana.feature.counter

import com.shivavashi.prana.domain.usecase.DecrementCountUseCase
import com.shivavashi.prana.domain.usecase.IncrementCountUseCase
import com.shivavashi.prana.domain.usecase.ObserveGoalUseCase
import com.shivavashi.prana.domain.usecase.ObserveHistoryUseCase
import com.shivavashi.prana.domain.usecase.ObserveTodayUseCase
import com.shivavashi.prana.domain.usecase.ResetCountUseCase
import com.shivavashi.prana.domain.usecase.SetCountUseCase
import com.shivavashi.prana.domain.usecase.SetGoalUseCase
import com.shivavashi.prana.testing.FakeCounterRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
        ObserveGoalUseCase(repository),
        IncrementCountUseCase(repository),
        DecrementCountUseCase(repository),
        ResetCountUseCase(repository),
        SetCountUseCase(repository),
        SetGoalUseCase(repository),
    )

    @Test
    fun incrementThenDecrementReturnsToStart() = runTest {
        val vm = viewModel()
        vm.onIntent(CounterIntent.Increment)
        vm.onIntent(CounterIntent.Increment)
        assertEquals(2, vm.state.first().todayCount)
        vm.onIntent(CounterIntent.Decrement)
        assertEquals(1, vm.state.first().todayCount)
    }

    @Test
    fun decrementClampsAtZero() = runTest {
        val vm = viewModel()
        vm.onIntent(CounterIntent.Decrement)
        assertEquals(0, vm.state.first().todayCount)
    }

    @Test
    fun incrementClampsAtDailyTarget() = runTest {
        val vm = viewModel()
        vm.onIntent(CounterIntent.SaveGoal(dailyTarget = 2, totalDays = 7))
        vm.onIntent(CounterIntent.Increment)
        vm.onIntent(CounterIntent.Increment)
        vm.onIntent(CounterIntent.Increment)
        val state = vm.state.first()
        assertEquals(2, state.todayCount)
        assertTrue(state.isDailyTargetReached)
        assertFalse(state.canIncrement)
    }

    @Test
    fun saveGoalUpdatesTargetAndDays() = runTest {
        val vm = viewModel()
        vm.onIntent(CounterIntent.SaveGoal(dailyTarget = 54, totalDays = 40))
        val state = vm.state.first()
        assertEquals(54, state.dailyTarget)
        assertEquals(40, state.totalDays)
        assertFalse(state.showSettings)
    }

    @Test
    fun saveCountSetsValueClampedToTarget() = runTest {
        val vm = viewModel()
        vm.onIntent(CounterIntent.SaveGoal(dailyTarget = 10, totalDays = 7))
        vm.onIntent(CounterIntent.SaveCount(5))
        assertEquals(5, vm.state.first().todayCount)
        vm.onIntent(CounterIntent.SaveCount(99))
        val state = vm.state.first()
        assertEquals(10, state.todayCount)
        assertFalse(state.showEditCount)
    }

    @Test
    fun resetAsksForConfirmationThenZeroes() = runTest {
        val vm = viewModel()
        vm.onIntent(CounterIntent.Increment)
        vm.onIntent(CounterIntent.Reset)
        assertTrue(vm.state.first().showResetConfirm)
        vm.onIntent(CounterIntent.ConfirmReset)
        val state = vm.state.first()
        assertFalse(state.showResetConfirm)
        assertEquals(0, state.todayCount)
    }

    @Test
    fun storageFailureSurfacesError() = runTest {
        repository.failWrites = true
        val vm = viewModel()
        vm.onIntent(CounterIntent.Increment)
        assertEquals(UiError.Storage, vm.state.first().error)
    }
}
