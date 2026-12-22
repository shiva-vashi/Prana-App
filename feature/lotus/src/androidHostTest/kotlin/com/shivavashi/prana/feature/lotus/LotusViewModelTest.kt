package com.shivavashi.prana.feature.lotus

import com.shivavashi.prana.domain.usecase.EditLotusTotalUseCase
import com.shivavashi.prana.domain.usecase.Lotus
import com.shivavashi.prana.domain.usecase.MarkLotusSeenUseCase
import com.shivavashi.prana.domain.usecase.ObserveLotusUseCase
import com.shivavashi.prana.domain.usecase.ObserveVowsUseCase
import com.shivavashi.prana.domain.usecase.SettleVowsUseCase
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.LotusGrowth
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.testing.FakeCountsRepository
import com.shivavashi.prana.testing.FakeGroupsRepository
import com.shivavashi.prana.testing.FakeLotusRepository
import com.shivavashi.prana.testing.FakeVowsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LotusViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val start = LocalDate(2026, 12, 1)
    private val counts = FakeCountsRepository()
    private val vows = FakeVowsRepository()
    private val lotus = FakeLotusRepository(recorded = 108)

    @BeforeTest
    fun setMain() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    private fun viewModel() = LotusViewModel(
        ObserveLotusUseCase(lotus, vows),
        EditLotusTotalUseCase(lotus),
        MarkLotusSeenUseCase(lotus),
        SettleVowsUseCase(ObserveVowsUseCase(vows, counts, FakeGroupsRepository(counts)), vows) {
            LocalDate(2027, 1, 1)
        },
    )

    @Test
    fun showingThePage_settlesFinishedVows() = runTest(dispatcher) {
        counts.dailyTotals.value = mapOf(1L to listOf(DayTotal(start, 108)))
        vows.create(Vow(0, 1, "A", "", 108, 21, start, restartOnMiss = false))
        val vm = viewModel()
        vm.state.launchIn(backgroundScope)

        assertEquals(LotusGrowth(108), vm.state.value.lotus?.growth)
        vm.onIntent(LotusIntent.Shown)
        assertEquals(LotusGrowth(108, diyas = 1), vm.state.value.lotus?.growth)
    }

    @Test
    fun theTotal_canBeEditedAndTakenBack() = runTest(dispatcher) {
        val vm = viewModel()
        vm.state.launchIn(backgroundScope)

        vm.onIntent(LotusIntent.SetTotal(10_800))
        vm.onIntent(LotusIntent.Seen(10_800))
        assertEquals(Lotus(LotusGrowth(10_800), added = 10_692, seen = 10_800), vm.state.value.lotus)
        vm.onIntent(LotusIntent.SetTotal(null))
        assertEquals(LotusGrowth(108), vm.state.value.lotus?.growth)
    }

    @Test
    fun onlyAFailedEdit_isAnError() = runTest(dispatcher) {
        val vm = viewModel()
        vm.state.launchIn(backgroundScope)
        lotus.failWrites = true

        vm.onIntent(LotusIntent.Seen(108))
        assertFalse(vm.state.value.hasError)
        vm.onIntent(LotusIntent.SetTotal(5))
        assertTrue(vm.state.value.hasError)
        vm.onIntent(LotusIntent.DismissError)
        assertFalse(vm.state.value.hasError)
    }
}
