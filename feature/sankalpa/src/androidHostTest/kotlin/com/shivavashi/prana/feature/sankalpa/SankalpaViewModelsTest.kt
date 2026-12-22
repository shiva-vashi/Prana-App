package com.shivavashi.prana.feature.sankalpa

import com.shivavashi.prana.domain.usecase.CreateVowUseCase
import com.shivavashi.prana.domain.usecase.DeleteVowUseCase
import com.shivavashi.prana.domain.usecase.EndVowUseCase
import com.shivavashi.prana.domain.usecase.ObserveGroupProgressUseCase
import com.shivavashi.prana.domain.usecase.ObserveSortedCountsUseCase
import com.shivavashi.prana.domain.usecase.ObserveVowsUseCase
import com.shivavashi.prana.domain.usecase.SettleVowsUseCase
import com.shivavashi.prana.domain.usecase.TodayProvider
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.VOW_LENGTHS
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.testing.FakeCountsRepository
import com.shivavashi.prana.testing.FakeGroupsRepository
import com.shivavashi.prana.testing.FakeVowsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SankalpaViewModelsTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val counts = FakeCountsRepository()
    private val groups = FakeGroupsRepository(counts)
    private val vows = FakeVowsRepository()
    private val start = LocalDate(2026, 12, 1)
    private var now = start
    private val today = TodayProvider { now }
    private val vow = Vow(0, 1, "Gayatri", "", dailyAmount = 10, lengthDays = 21, startDay = start, false)

    @BeforeTest
    fun setMain() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    private fun CoroutineScope.listViewModel(): SankalpaViewModel {
        val observe = ObserveVowsUseCase(vows, counts, groups)
        val settle = SettleVowsUseCase(observe, vows, today)
        return SankalpaViewModel(observe, settle, EndVowUseCase(vows, today), DeleteVowUseCase(vows), today)
            .also { it.state.launchIn(this) }
    }

    private fun newVowViewModel() = NewVowViewModel(
        ObserveSortedCountsUseCase(counts),
        ObserveGroupProgressUseCase(counts, groups, today),
        CreateVowUseCase(vows),
        today,
    )

    @Test
    fun list_showsActiveVowsWithTodaysProgress() = runTest(dispatcher) {
        counts.create("Gayatri", null)
        vows.create(vow)
        val vm = backgroundScope.listViewModel()
        counts.dailyTotals.value = mapOf(1L to listOf(DayTotal(start, 4)))
        val active = vm.state.value.active.single()
        assertEquals(4, active.progress.todayAmount)
        assertFalse(vm.state.value.isLoading)
        assertTrue(vm.state.value.closed.isEmpty())
    }

    @Test
    fun shownOnANewDay_movesTheVowOn() = runTest(dispatcher) {
        vows.create(vow)
        val vm = backgroundScope.listViewModel()
        now = start.plus(2, DateTimeUnit.DAY)
        assertEquals(1, vm.state.value.active.single().progress.dayNumber)
        vm.onIntent(SankalpaIntent.Shown)
        assertEquals(3, vm.state.value.active.single().progress.dayNumber)
        assertEquals(2, vm.state.value.active.single().progress.missedDays)
    }

    @Test
    fun shownAfterTheLastDay_movesTheVowToCompleted() = runTest(dispatcher) {
        vows.create(vow)
        counts.dailyTotals.value = mapOf(1L to listOf(DayTotal(start, 10)))
        now = start.plus(21, DateTimeUnit.DAY)
        val vm = backgroundScope.listViewModel()
        vm.onIntent(SankalpaIntent.Shown)
        assertTrue(vm.state.value.active.isEmpty())
        assertEquals(VowStatus.COMPLETED, vm.state.value.closed.single().vow.status)
    }

    @Test
    fun endAndRemove() = runTest(dispatcher) {
        vows.create(vow)
        val vm = backgroundScope.listViewModel()
        vm.onIntent(SankalpaIntent.End(vm.state.value.active.single().item))
        assertEquals(VowStatus.ENDED, vm.state.value.closed.single().vow.status)
        vm.onIntent(SankalpaIntent.Remove(1))
        assertTrue(vm.state.value.closed.isEmpty())
    }

    @Test
    fun aFailedWrite_isShownUntilDismissed() = runTest(dispatcher) {
        vows.create(vow)
        val vm = backgroundScope.listViewModel()
        vows.failWrites = true
        vm.onIntent(SankalpaIntent.Remove(1))
        assertTrue(vm.state.value.hasError)
        vm.onIntent(SankalpaIntent.DismissError)
        assertFalse(vm.state.value.hasError)
    }

    @Test
    fun form_offersOnlyOpenCountsAndPicksTheOnlyOne() = runTest(dispatcher) {
        counts.create("Done", 1)
        counts.setDone(1, 1)
        counts.completeReached()
        counts.create("Gayatri", null)
        val vm = newVowViewModel()
        assertEquals(listOf("Gayatri"), vm.state.value.counts.map { it.title })
        assertEquals(2L, vm.state.value.countId)
        assertTrue(vm.state.value.canBegin)
    }

    @Test
    fun form_waitsForAChoiceBetweenSeveralCounts() = runTest(dispatcher) {
        counts.create("A", null)
        counts.create("B", null)
        val vm = newVowViewModel()
        assertNull(vm.state.value.count)
        assertFalse(vm.state.value.canBegin)
        vm.onIntent(NewVowIntent.Begin)
        assertTrue(vows.vows.value.isEmpty())
        vm.onIntent(NewVowIntent.ChooseCount(2))
        assertTrue(vm.state.value.canBegin)
    }

    @Test
    fun form_checksTheAmount() = runTest(dispatcher) {
        counts.create("A", null)
        val vm = newVowViewModel()
        vm.onIntent(NewVowIntent.ChangeAmount("1a0.8"))
        assertEquals("108", vm.state.value.amount)
        listOf("", "0", "100001").forEach {
            vm.onIntent(NewVowIntent.ChangeAmount(it))
            assertFalse(vm.state.value.canBegin, "\"$it\"")
        }
        vm.onIntent(NewVowIntent.ChangeAmount("100000"))
        assertTrue(vm.state.value.canBegin)
    }

    @Test
    fun form_refusesACountThatWouldLockFirst() = runTest(dispatcher) {
        counts.create("A", 108 * 21)
        val vm = newVowViewModel()
        assertFalse(vm.state.value.isGoalTooSmall)
        vm.onIntent(NewVowIntent.ChangeLength("40"))
        assertTrue(vm.state.value.isGoalTooSmall)
        assertFalse(vm.state.value.canBegin)
    }

    @Test
    fun begin_savesEveryChoiceOnce() = runTest(dispatcher) {
        counts.create("Gayatri", null)
        val vm = newVowViewModel()
        vm.onIntent(NewVowIntent.ChangeAmount("216"))
        vm.onIntent(NewVowIntent.ChangeLength("108"))
        vm.onIntent(NewVowIntent.ChangeIntention("For peace"))
        vm.onIntent(NewVowIntent.SetRestartOnMiss(true))
        vm.onIntent(NewVowIntent.Begin)
        vm.onIntent(NewVowIntent.Begin)
        assertTrue(vm.state.value.isSaved)
        assertEquals(
            listOf(Vow(1, 1, "Gayatri", "For peace", 216, 108, start, restartOnMiss = true)),
            vows.vows.value,
        )
    }

    @Test
    fun begin_thatFailsCanBeTriedAgain() = runTest(dispatcher) {
        counts.create("Gayatri", null)
        val vm = newVowViewModel()
        vows.failWrites = true
        vm.onIntent(NewVowIntent.Begin)
        assertTrue(vm.state.value.hasError)
        assertTrue(vm.state.value.canBegin)
    }

    @Test
    fun form_takesAnyLengthUpToAYear() = runTest(dispatcher) {
        counts.create("A", null)
        val vm = newVowViewModel()
        listOf("", "0", "366").forEach {
            vm.onIntent(NewVowIntent.ChangeLength(it))
            assertFalse(vm.state.value.canBegin, "\"$it\"")
        }
        vm.onIntent(NewVowIntent.ChangeLength("36-5"))
        assertEquals(365, vm.state.value.lengthDays)
        vm.onIntent(NewVowIntent.ChangeLength("11"))
        vm.onIntent(NewVowIntent.Begin)
        assertEquals(11, vows.vows.value.single().lengthDays)
    }

    @Test
    fun dayMarks_fillTheirRowsWhenTheyCan() {
        assertEquals(listOf(21, 20, 18), VOW_LENGTHS.map(::columnsFor))
        assertEquals(listOf(21, 21, 21), listOf(1, 11, 365).map(::columnsFor))
    }

    @Test
    fun intention_hasALimit() = runTest(dispatcher) {
        val vm = newVowViewModel()
        vm.onIntent(NewVowIntent.ChangeIntention("x".repeat(300)))
        assertEquals(200, vm.state.value.intention.length)
    }

    @Test
    fun form_offersGroupsThatCanBeCounted() = runTest(dispatcher) {
        counts.create("A", 1)
        counts.create("B", null)
        groups.create("Shiva", null, 100, null, setOf(1, 2))
        groups.create("Family", null, 100, null, setOf(2))
        groups.create("Finished", null, 100, null, setOf(1))
        groups.create("Empty", null, 100, null, emptySet())
        counts.setDone(1, 1)
        counts.completeReached()
        assertEquals(listOf("Family", "Shiva"), newVowViewModel().state.value.groups.map { it.group.name })
    }

    @Test
    fun form_aGroupReplacesTheCountAndIsSaved() = runTest(dispatcher) {
        counts.create("A", null)
        groups.create("Family", null, 100, null, setOf(1))
        val vm = newVowViewModel()
        assertEquals(1L, vm.state.value.countId)
        vm.onIntent(NewVowIntent.ChooseGroup(1))
        // A change to the only count doesn't choose it again.
        counts.rename(1, "B")
        assertNull(vm.state.value.countId)
        vm.onIntent(NewVowIntent.ChooseCount(1))
        assertNull(vm.state.value.groupId)
        vm.onIntent(NewVowIntent.ChooseGroup(1))
        vm.onIntent(NewVowIntent.Begin)
        assertEquals(
            listOf(Vow(1, 0, "Family", "", 108, 21, start, restartOnMiss = false, groupId = 1)),
            vows.vows.value,
        )
    }

    @Test
    fun form_addsUpTheGoalsOfAGroup() = runTest(dispatcher) {
        counts.create("A", 108 * 20)
        counts.create("B", 108)
        groups.create("Family", null, 100, null, setOf(1, 2))
        val vm = newVowViewModel()
        vm.onIntent(NewVowIntent.ChooseGroup(1))
        assertTrue(vm.state.value.canBegin)
        vm.onIntent(NewVowIntent.ChangeLength("22"))
        assertTrue(vm.state.value.isGoalTooSmall)
        assertEquals(2_268L, vm.state.value.japaLeft)
    }
}
