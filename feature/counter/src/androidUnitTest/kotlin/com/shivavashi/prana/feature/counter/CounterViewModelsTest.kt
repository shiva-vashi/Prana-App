package com.shivavashi.prana.feature.counter

import com.shivavashi.prana.domain.usecase.AdjustCountUseCase
import com.shivavashi.prana.domain.usecase.CreateCountUseCase
import com.shivavashi.prana.domain.usecase.DeleteCountUseCase
import com.shivavashi.prana.domain.usecase.ObserveCountUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.ObserveSortedCountsUseCase
import com.shivavashi.prana.domain.usecase.RenameCountUseCase
import com.shivavashi.prana.domain.usecase.ResetCountUseCase
import com.shivavashi.prana.domain.usecase.RestoreCountUseCase
import com.shivavashi.prana.domain.usecase.SetDoneUseCase
import com.shivavashi.prana.domain.usecase.UpdateCountSettingsUseCase
import com.shivavashi.prana.domain.usecase.UpdateCounterSettingsUseCase
import com.shivavashi.prana.feature.counter.detail.CounterDialog
import com.shivavashi.prana.feature.counter.detail.CounterIntent
import com.shivavashi.prana.feature.counter.detail.CounterViewModel
import com.shivavashi.prana.feature.counter.list.CountListIntent
import com.shivavashi.prana.feature.counter.list.CountListViewModel
import com.shivavashi.prana.feature.counter.list.ListDialog
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.SortField
import com.shivavashi.prana.model.SortOption
import com.shivavashi.prana.testing.FakeCountsRepository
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CounterViewModelsTest {

    private val repository = FakeCountsRepository()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun listVm() = CountListViewModel(
        ObserveSortedCountsUseCase(repository),
        ObserveCounterSettingsUseCase(repository),
        CreateCountUseCase(repository),
        RenameCountUseCase(repository),
        ResetCountUseCase(repository),
        UpdateCountSettingsUseCase(repository),
        UpdateCounterSettingsUseCase(repository),
        DeleteCountUseCase(repository),
        RestoreCountUseCase(repository),
    )

    private fun counterVm(id: Long) = CounterViewModel(
        id,
        ObserveCountUseCase(repository),
        ObserveCounterSettingsUseCase(repository),
        AdjustCountUseCase(repository),
        SetDoneUseCase(repository),
        ResetCountUseCase(repository),
        UpdateCountSettingsUseCase(repository),
    )

    @Test
    fun createRenameAndSort() = runTest {
        val vm = listVm()
        vm.onIntent(CountListIntent.OpenDialog(ListDialog.NewCount))
        vm.onIntent(CountListIntent.Create("Gayatri", 108))
        vm.onIntent(CountListIntent.Create("Arunachala", null))
        assertNull(vm.state.value.dialog)
        vm.onIntent(CountListIntent.Rename(1, "Gayatri Mantra"))
        vm.onIntent(CountListIntent.SetSort(SortOption(SortField.TITLE, descending = false)))
        assertEquals(listOf("Arunachala", "Gayatri Mantra"), vm.state.value.counts.map { it.title })
        assertEquals(SortField.TITLE, vm.state.value.settings.sort.field)
    }

    @Test
    fun deleteThenUndoRestores() = runTest {
        val vm = listVm()
        vm.onIntent(CountListIntent.Create("Gayatri", null))
        val count = vm.state.value.counts.single()
        vm.onIntent(CountListIntent.Delete(count))
        assertTrue(vm.state.value.counts.isEmpty())
        assertEquals(count, vm.state.value.lastDeleted)
        vm.onIntent(CountListIntent.UndoDelete)
        assertEquals(listOf(count), vm.state.value.counts)
        assertNull(vm.state.value.lastDeleted)
    }

    @Test
    fun resetFromListZeroesCount() = runTest {
        val vm = listVm()
        vm.onIntent(CountListIntent.Create("Gayatri", null))
        repository.setDone(1, 40)
        vm.onIntent(CountListIntent.ConfirmReset(1))
        assertEquals(0, vm.state.value.counts.single().done)
    }

    @Test
    fun globalSettingsFlowToCountsUsingDefault() = runTest {
        listVm().onIntent(CountListIntent.Create("Gayatri", 108))
        val list = listVm()
        list.onIntent(CountListIntent.SaveGlobalSettings(CounterViewMode.CLASSIC, sound = false, haptics = true))
        val counter = counterVm(1)
        assertEquals(CounterViewMode.CLASSIC, counter.state.value.view)
        assertFalse(counter.state.value.sound)
        // A per-count override wins over the default.
        counter.onIntent(CounterIntent.SaveSettings(
            goal = 108,
            view = CounterViewMode.BIG_MINUS,
            sound = true,
            haptics = null,
        ))
        assertEquals(CounterViewMode.BIG_MINUS, counter.state.value.view)
        assertTrue(counter.state.value.sound)
    }

    @Test
    fun countingPassesGoalAndBigMinusGoesNegative() = runTest {
        listVm().onIntent(CountListIntent.Create("Gayatri", 2))
        val vm = counterVm(1)
        repeat(3) { vm.onIntent(CounterIntent.Increment) }
        val count = vm.state.value.count!!
        assertEquals(3, count.done)
        assertTrue(count.isGoalReached)
        assertEquals(-1, count.remaining)
    }

    @Test
    fun decrementNeverGoesBelowZero() = runTest {
        listVm().onIntent(CountListIntent.Create("Gayatri", null))
        val vm = counterVm(1)
        vm.onIntent(CounterIntent.Decrement)
        assertEquals(0, vm.state.value.count!!.done)
    }

    @Test
    fun bigMinusWithoutGoalNeedsGoal() = runTest {
        listVm().onIntent(CountListIntent.Create("Gayatri", null))
        val vm = counterVm(1)
        vm.onIntent(CounterIntent.SaveSettings(
            goal = null,
            view = CounterViewMode.BIG_MINUS,
            sound = null,
            haptics = null,
        ))
        assertTrue(vm.state.value.needsGoal)
    }

    @Test
    fun editAndResetFromCounter() = runTest {
        listVm().onIntent(CountListIntent.Create("Gayatri", null))
        val vm = counterVm(1)
        vm.onIntent(CounterIntent.OpenDialog(CounterDialog.EditCount))
        vm.onIntent(CounterIntent.SaveDone(250))
        assertEquals(250, vm.state.value.count!!.done)
        assertNull(vm.state.value.dialog)
        vm.onIntent(CounterIntent.ConfirmReset)
        assertEquals(0, vm.state.value.count!!.done)
    }

    @Test
    fun deletedCountIsMissing() = runTest {
        listVm().onIntent(CountListIntent.Create("Gayatri", null))
        val vm = counterVm(1)
        repository.delete(1)
        assertTrue(vm.state.value.isMissing)
    }

    @Test
    fun storageFailureSurfacesError() = runTest {
        repository.failWrites = true
        val vm = listVm()
        vm.onIntent(CountListIntent.Create("Gayatri", null))
        assertEquals(UiError.Storage, vm.state.value.error)
    }
}
