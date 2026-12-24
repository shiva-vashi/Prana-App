package com.shivavashi.prana.feature.sankalpa

import androidx.lifecycle.SavedStateHandle
import com.shivavashi.prana.domain.usecase.CreateVowUseCase
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.domain.usecase.DeleteVowUseCase
import com.shivavashi.prana.domain.usecase.EndVowUseCase
import com.shivavashi.prana.domain.usecase.ObserveVowsUseCase
import com.shivavashi.prana.domain.usecase.RestoreVowUseCase
import com.shivavashi.prana.domain.usecase.SetVowActionDoneUseCase
import com.shivavashi.prana.domain.usecase.SettleVowsUseCase
import com.shivavashi.prana.domain.usecase.TodayProvider
import com.shivavashi.prana.model.MAX_VOW_ACTIONS
import com.shivavashi.prana.model.VOW_LENGTHS
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.testing.FakeClock
import com.shivavashi.prana.testing.FakeVowsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days

@OptIn(ExperimentalCoroutinesApi::class)
class SankalpaViewModelsTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val vows = FakeVowsRepository()
    private val start = LocalDate(2026, 12, 1)
    private val clock = FakeClock(start)
    private val currentDay = CurrentDay(clock) { TimeZone.UTC }
    private val today = TodayProvider { clock.now().toLocalDateTime(TimeZone.UTC).date }
    private val vow = Vow(0, "Morning", "", listOf("Lamp"), lengthDays = 21, startDay = start, false)

    @BeforeTest
    fun setMain() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    private fun CoroutineScope.listViewModel(): SankalpaViewModel {
        val observe = ObserveVowsUseCase(vows)
        return SankalpaViewModel(
            observe,
            SetVowActionDoneUseCase(vows, today),
            SettleVowsUseCase(observe, vows, today),
            EndVowUseCase(vows, today),
            DeleteVowUseCase(vows),
            RestoreVowUseCase(vows),
            currentDay,
        ).also { it.state.launchIn(this) }
    }

    /** That many days later the user returns to the app. */
    private fun TestScope.returnAfter(days: Int) {
        clock.time += days.days
        backgroundScope.launch { currentDay.follow() }
    }

    private fun newVowViewModel(saved: SavedStateHandle = SavedStateHandle()) =
        NewVowViewModel(CreateVowUseCase(vows), today, saved)

    /** The form with everything filled in. */
    private fun filledIn() = newVowViewModel().apply {
        onIntent(NewVowIntent.ChangeName("Morning"))
        onIntent(NewVowIntent.ChangeAction(0, "Lamp"))
    }

    @Test
    fun ticking_movesTodaysProgress() = runTest(dispatcher) {
        vows.create(vow)
        val vm = backgroundScope.listViewModel()
        assertFalse(vm.state.value.isLoading)
        assertTrue(vm.state.value.closed.isEmpty())
        assertFalse(vm.state.value.active.single().progress.isTodayKept)

        vm.onIntent(SankalpaIntent.SetDone(vm.state.value.active.single().vow, start, position = 0, isDone = true))
        assertTrue(vm.state.value.active.single().progress.isTodayKept)
        vm.onIntent(SankalpaIntent.SetDone(vm.state.value.active.single().vow, start, position = 0, isDone = false))
        assertFalse(vm.state.value.active.single().progress.isTodayKept)
    }

    @Test
    fun tickingAtMidnight_countsForTheDayThePageShows() = runTest(dispatcher) {
        vows.create(vow)
        val vm = backgroundScope.listViewModel()
        // The page doesn't know yet.
        clock.time += 1.days
        vm.onIntent(SankalpaIntent.SetDone(vm.state.value.active.single().vow, start, position = 0, isDone = true))
        assertEquals(mapOf(start to setOf(0)), vm.state.value.active.single().vow.done)
    }

    @Test
    fun tickingTheLastAction_waitsForTheNextVisitToComplete() = runTest(dispatcher) {
        vows.create(vow.copy(lengthDays = 1))
        val vm = backgroundScope.listViewModel()
        vm.onIntent(SankalpaIntent.SetDone(vm.state.value.active.single().vow, start, position = 0, isDone = true))
        assertTrue(vm.state.value.active.single().progress.isSettled)
        vm.onIntent(SankalpaIntent.Shown)
        assertEquals(VowStatus.COMPLETED, vm.state.value.closed.single().status)
    }

    @Test
    fun aNewDay_movesTheVowOnByItself() = runTest(dispatcher) {
        vows.create(vow)
        val vm = backgroundScope.listViewModel()
        assertEquals(1, vm.state.value.active.single().progress.dayNumber)
        returnAfter(days = 2)
        assertEquals(3, vm.state.value.active.single().progress.dayNumber)
        assertEquals(2, vm.state.value.active.single().progress.missedDays)
    }

    @Test
    fun shownAfterTheLastDay_movesTheVowToCompleted() = runTest(dispatcher) {
        vows.create(vow.copy(done = mapOf(start to setOf(0))))
        returnAfter(days = 22)
        val vm = backgroundScope.listViewModel()
        vm.onIntent(SankalpaIntent.Shown)
        assertTrue(vm.state.value.active.isEmpty())
        assertEquals(VowStatus.COMPLETED, vm.state.value.closed.single().status)
    }

    @Test
    fun ending_canBeUndoneWithItsTicks() = runTest(dispatcher) {
        vows.create(vow.copy(done = mapOf(start to setOf(0))))
        val before = vows.vows.value
        val vm = backgroundScope.listViewModel()
        vm.onIntent(SankalpaIntent.End(1))
        assertEquals(VowStatus.ENDED, vm.state.value.closed.single().status)
        assertEquals(false, vm.state.value.undo?.isRemoved)

        vm.onIntent(SankalpaIntent.Undo)
        assertEquals(before, vows.vows.value)
        assertNull(vm.state.value.undo)
    }

    @Test
    fun removing_canBeUndoneInItsPlace() = runTest(dispatcher) {
        repeat(3) { vows.create(vow) }
        val vm = backgroundScope.listViewModel()
        (1L..3L).forEach { vm.onIntent(SankalpaIntent.End(it)) }
        val before = vows.vows.value
        vm.onIntent(SankalpaIntent.Remove(2))
        assertEquals(listOf(3L, 1L), vm.state.value.closed.map { it.id })
        assertEquals(true, vm.state.value.undo?.isRemoved)

        vm.onIntent(SankalpaIntent.Undo)
        assertEquals(before, vows.vows.value)
    }

    @Test
    fun undo_doesNothingOnceItsMessageIsGone() = runTest(dispatcher) {
        vows.create(vow)
        val vm = backgroundScope.listViewModel()
        vm.onIntent(SankalpaIntent.End(1))
        vm.onIntent(SankalpaIntent.ClearUndo)
        assertNull(vm.state.value.undo)
        vm.onIntent(SankalpaIntent.Undo)
        assertEquals(VowStatus.ENDED, vm.state.value.closed.single().status)
    }

    @Test
    fun endingTwice_stillBringsBackTheActiveOne() = runTest(dispatcher) {
        vows.create(vow)
        val vm = backgroundScope.listViewModel()
        repeat(2) { vm.onIntent(SankalpaIntent.End(1)) }
        vm.onIntent(SankalpaIntent.Undo)
        assertEquals(VowStatus.ACTIVE, vm.state.value.active.single().vow.status)
    }

    @Test
    fun aFailedEnd_offersNoUndo() = runTest(dispatcher) {
        vows.create(vow)
        val vm = backgroundScope.listViewModel()
        vows.failWrites = true
        vm.onIntent(SankalpaIntent.End(1))
        assertTrue(vm.state.value.hasError)
        assertNull(vm.state.value.undo)
    }

    @Test
    fun aFailedWrite_isShownUntilDismissed() = runTest(dispatcher) {
        vows.create(vow)
        val vm = backgroundScope.listViewModel()
        vm.onIntent(SankalpaIntent.End(1))
        vows.failWrites = true
        vm.onIntent(SankalpaIntent.Remove(1))
        assertTrue(vm.state.value.hasError)
        vm.onIntent(SankalpaIntent.DismissError)
        assertFalse(vm.state.value.hasError)
    }

    @Test
    fun form_isThereAgainAfterTheSystemClosedTheApp() = runTest(dispatcher) {
        val saved = SavedStateHandle()
        val before = newVowViewModel(saved)
        before.onIntent(NewVowIntent.ChangeName("Morning"))
        before.onIntent(NewVowIntent.ChangeAction(0, "Lamp"))
        before.onIntent(NewVowIntent.AddAction)
        before.onIntent(NewVowIntent.ChangeLength(""))
        before.onIntent(NewVowIntent.ChangeIntention("For \"peace\""))
        before.onIntent(NewVowIntent.SetRestartOnMiss(true))
        vows.failWrites = true
        before.onIntent(NewVowIntent.Begin)

        val expected = NewVowState("Morning", listOf("Lamp", ""), "", "For \"peace\"", restartOnMiss = true)
        assertEquals(expected, newVowViewModel(saved).state.value)
    }

    @Test
    fun form_needsANameAndAnAction() = runTest(dispatcher) {
        val vm = newVowViewModel()
        assertFalse(vm.state.value.canBegin)
        vm.onIntent(NewVowIntent.ChangeName("Morning"))
        vm.onIntent(NewVowIntent.ChangeAction(0, "  "))
        assertFalse(vm.state.value.canBegin)
        vm.onIntent(NewVowIntent.Begin)
        assertTrue(vows.vows.value.isEmpty())
        vm.onIntent(NewVowIntent.ChangeAction(0, "Lamp"))
        assertTrue(vm.state.value.canBegin)
        vm.onIntent(NewVowIntent.ChangeName(" "))
        assertFalse(vm.state.value.canBegin)
    }

    @Test
    fun form_addsAndRemovesActionsButKeepsOneField() = runTest(dispatcher) {
        val vm = filledIn()
        vm.onIntent(NewVowIntent.AddAction)
        vm.onIntent(NewVowIntent.ChangeAction(1, "Shloka"))
        assertEquals(listOf("Lamp", "Shloka"), vm.state.value.actions)
        vm.onIntent(NewVowIntent.RemoveAction(0))
        assertEquals(listOf("Shloka"), vm.state.value.actions)
        vm.onIntent(NewVowIntent.RemoveAction(0))
        assertEquals(listOf(""), vm.state.value.actions)

        repeat(20) { vm.onIntent(NewVowIntent.AddAction) }
        assertEquals(MAX_VOW_ACTIONS, vm.state.value.actions.size)
        assertFalse(vm.state.value.canAddAction)
    }

    @Test
    fun begin_savesEveryChoiceOnce() = runTest(dispatcher) {
        val vm = filledIn()
        // An empty field is left out.
        vm.onIntent(NewVowIntent.AddAction)
        vm.onIntent(NewVowIntent.ChangeLength("108"))
        vm.onIntent(NewVowIntent.ChangeIntention("For peace"))
        vm.onIntent(NewVowIntent.SetRestartOnMiss(true))
        vm.onIntent(NewVowIntent.Begin)
        vm.onIntent(NewVowIntent.Begin)
        assertTrue(vm.state.value.isSaved)
        assertEquals(
            listOf(Vow(1, "Morning", "For peace", listOf("Lamp"), 108, start, restartOnMiss = true)),
            vows.vows.value,
        )
    }

    @Test
    fun begin_thatFailsCanBeTriedAgain() = runTest(dispatcher) {
        val vm = filledIn()
        vows.failWrites = true
        vm.onIntent(NewVowIntent.Begin)
        assertTrue(vm.state.value.hasError)
        assertTrue(vm.state.value.canBegin)
    }

    @Test
    fun form_takesAnyLengthUpToAYear() = runTest(dispatcher) {
        val vm = filledIn()
        listOf("", "0", "366").forEach {
            vm.onIntent(NewVowIntent.ChangeLength(it))
            assertFalse(vm.state.value.canBegin, "\"$it\"")
        }
        vm.onIntent(NewVowIntent.ChangeLength("36-5"))
        assertEquals(365, vm.state.value.lengthDays)
        vm.onIntent(NewVowIntent.ChangeLength("११"))
        assertEquals("11", vm.state.value.length)
        vm.onIntent(NewVowIntent.Begin)
        assertEquals(11, vows.vows.value.single().lengthDays)
    }

    @Test
    fun dayMarks_fillTheirRowsWhenTheyCan() {
        assertEquals(listOf(21, 20, 18), VOW_LENGTHS.map(::columnsFor))
        assertEquals(listOf(21, 21, 21), listOf(1, 11, 365).map(::columnsFor))
    }

    @Test
    fun texts_haveALimit() = runTest(dispatcher) {
        val vm = newVowViewModel()
        val long = "x".repeat(300)
        vm.onIntent(NewVowIntent.ChangeName(long))
        vm.onIntent(NewVowIntent.ChangeAction(0, long))
        vm.onIntent(NewVowIntent.ChangeIntention(long))
        val state = vm.state.value
        assertEquals(
            listOf(100, 100, 200),
            listOf(state.name, state.actions.single(), state.intention).map {
                it.length
            },
        )
    }
}
