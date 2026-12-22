package com.shivavashi.prana.feature.lotus

import com.shivavashi.prana.domain.usecase.ChooseLotusSourceUseCase
import com.shivavashi.prana.domain.usecase.ObserveLotusUseCase
import com.shivavashi.prana.domain.usecase.ObserveVowsUseCase
import com.shivavashi.prana.domain.usecase.SettleVowsUseCase
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.JapaSource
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

    @BeforeTest
    fun setMain() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun page_settlesFinishedVowsAndFollowsTheChoice() = runTest(dispatcher) {
        val start = LocalDate(2026, 12, 1)
        val counts = FakeCountsRepository().apply {
            dailyTotals.value = mapOf(1L to listOf(DayTotal(start, 108)))
        }
        val vows = FakeVowsRepository().apply {
            create(Vow(0, 1, "A", "", 108, 21, start, restartOnMiss = false))
        }
        val lotus = FakeLotusRepository(JapaSource.All to 108, JapaSource.OfCount(1) to 7)
        val groups = FakeGroupsRepository(counts)
        val settle = SettleVowsUseCase(ObserveVowsUseCase(vows, counts, groups), vows) { LocalDate(2027, 1, 1) }
        val vm =
            LotusViewModel(ObserveLotusUseCase(lotus, vows, counts, groups), ChooseLotusSourceUseCase(lotus), settle)
        vm.state.launchIn(backgroundScope)

        assertEquals(LotusGrowth(108, goldenFlowers = 0), vm.state.value.lotus?.growth)
        vm.onIntent(LotusIntent.Shown)
        assertEquals(LotusGrowth(108, goldenFlowers = 1), vm.state.value.lotus?.growth)

        counts.create("A", null)
        vm.onIntent(LotusIntent.Choose(JapaSource.OfCount(1)))
        assertEquals(LotusGrowth(7, goldenFlowers = 1), vm.state.value.lotus?.growth)
        lotus.failWrites = true
        vm.onIntent(LotusIntent.Choose(JapaSource.All))
        assertEquals(JapaSource.OfCount(1), vm.state.value.lotus?.source)
        assertTrue(vm.state.value.hasError)
        vm.onIntent(LotusIntent.DismissError)
        assertFalse(vm.state.value.hasError)
    }
}
