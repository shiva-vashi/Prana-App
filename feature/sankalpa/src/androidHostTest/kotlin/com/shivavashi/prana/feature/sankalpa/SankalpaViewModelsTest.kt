package com.shivavashi.prana.feature.sankalpa

import androidx.lifecycle.SavedStateHandle
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.domain.usecase.TodayProvider
import com.shivavashi.prana.domain.usecase.VowUseCases
import com.shivavashi.prana.model.MAX_VOW_ACTIONS
import com.shivavashi.prana.model.VOW_LENGTHS
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.VowTarget
import com.shivavashi.prana.model.editedTo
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
import kotlinx.datetime.DayOfWeek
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
    private val vow = Vow(0, "Morning", "", listOf("Lamp"), length = 21, startDay = start, false)

    @BeforeTest
    fun setMain() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    private fun CoroutineScope.listViewModel() =
        SankalpaViewModel(VowUseCases(vows, today), currentDay).also { it.state.launchIn(this) }

    /** That many days later the user returns to the app. */
    private fun TestScope.returnAfter(days: Int) {
        clock.time += days.days
        backgroundScope.launch { currentDay.follow() }
    }

    private fun newVowViewModel(saved: SavedStateHandle = SavedStateHandle()) =
        NewVowViewModel(VowUseCases(vows, today), currentDay, saved)

    private fun NewVowViewModel.canBegin() = state.value.canBegin(today.value)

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
        vows.create(vow.copy(length = 1))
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
        assertEquals(1, vm.state.value.active.single().progress.number)
        returnAfter(days = 2)
        assertEquals(3, vm.state.value.active.single().progress.number)
        assertEquals(2, vm.state.value.active.single().progress.missedTurns)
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
    fun aVowThatHasNotStarted_canBeRemovedAndBroughtBack() = runTest(dispatcher) {
        vows.create(vow.copy(startDay = LocalDate(2026, 12, 2)))
        val before = vows.vows.value
        val vm = backgroundScope.listViewModel()
        vm.onIntent(SankalpaIntent.End(1))
        assertEquals(before, vows.vows.value)
        assertNull(vm.state.value.undo)

        vm.onIntent(SankalpaIntent.Remove(1))
        assertTrue(vows.vows.value.isEmpty())
        assertEquals(true, vm.state.value.undo?.isRemoved)
        vm.onIntent(SankalpaIntent.Undo)
        assertEquals(before, vows.vows.value)
    }

    @Test
    fun anActiveVow_isNotRemovedWithoutEndingIt() = runTest(dispatcher) {
        vows.create(vow)
        val vm = backgroundScope.listViewModel()
        vm.onIntent(SankalpaIntent.Remove(1))
        assertEquals(1, vows.vows.value.size)
        assertNull(vm.state.value.undo)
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
        assertFalse(vm.canBegin())
        vm.onIntent(NewVowIntent.ChangeName("Morning"))
        vm.onIntent(NewVowIntent.ChangeAction(0, "  "))
        assertFalse(vm.canBegin())
        vm.onIntent(NewVowIntent.Begin)
        assertTrue(vows.vows.value.isEmpty())
        vm.onIntent(NewVowIntent.ChangeAction(0, "Lamp"))
        assertTrue(vm.canBegin())
        vm.onIntent(NewVowIntent.ChangeName(" "))
        assertFalse(vm.canBegin())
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
        assertTrue(vm.canBegin())
    }

    @Test
    fun form_takesAnyLengthUpToAYear() = runTest(dispatcher) {
        val vm = filledIn()
        listOf("", "0", "366").forEach {
            vm.onIntent(NewVowIntent.ChangeLength(it))
            assertFalse(vm.canBegin(), "\"$it\"")
        }
        vm.onIntent(NewVowIntent.ChangeLength("36-5"))
        assertEquals(365, vm.state.value.lengthNumber)
        vm.onIntent(NewVowIntent.ChangeLength("११"))
        assertEquals("11", vm.state.value.length)
        vm.onIntent(NewVowIntent.Begin)
        assertEquals(11, vows.vows.value.single().length)
    }

    private suspend fun editing(vow: Vow, saved: SavedStateHandle = SavedStateHandle()): NewVowViewModel {
        vows.create(vow)
        saved["vowId"] = 1L
        return newVowViewModel(saved)
    }

    @Test
    fun edit_opensWithEverythingOfTheVow() = runTest(dispatcher) {
        val kinds = listOf(
            VowRhythm.Daily,
            VowRhythm.Weekly(setOf(DayOfWeek.MONDAY)),
            VowRhythm.Monthly(day = 31),
            VowRhythm.Monthly(day = null),
            VowRhythm.Once(),
            VowRhythm.Once(VowTarget(700, "verses")),
            VowRhythm.Once(VowTarget(700, unit = null)),
        )
        kinds.forEach { rhythm ->
            vows.vows.value = emptyList()
            val before = Vow(1, "Morning", "Peace", listOf("Lamp", "Shloka"), 12, start, false, rhythm = rhythm)
                .let { if (it.target == null) it else it.copy(actions = emptyList()) }
            val vm = editing(before)
            assertEquals(before, vm.state.value.toVow(start), "$rhythm")
            vm.onIntent(NewVowIntent.Begin)
            assertTrue(vm.state.value.isSaved)
            assertEquals(listOf(before), vows.vows.value)
        }
    }

    @Test
    fun edit_savesTheNewTermsAndKeepsTheTicksOfTheirActions() = runTest(dispatcher) {
        val vm = editing(vow.copy(actions = listOf("Lamp", "Shloka"), done = mapOf(start to setOf(1))))
        vm.onIntent(NewVowIntent.AddAction)
        vm.onIntent(NewVowIntent.ChangeAction(2, "Walk"))
        vm.onIntent(NewVowIntent.RemoveAction(0))
        vm.onIntent(NewVowIntent.ChangeName("Evening"))
        vm.onIntent(NewVowIntent.Begin)
        val edited = vows.vows.value.single()
        assertEquals(listOf("Evening", listOf("Shloka", "Walk")), listOf(edited.name, edited.actions))
        assertEquals(mapOf(start to setOf(0)), edited.done)
    }

    @Test
    fun edit_comesBackAsTyped() = runTest(dispatcher) {
        val saved = SavedStateHandle()
        editing(vow, saved).onIntent(NewVowIntent.ChangeName("Evening"))
        val after = newVowViewModel(saved).state.value
        assertEquals(listOf("Evening", true), listOf(after.name, after.isEditing))
        assertEquals(1L, after.toVow(start)?.id)
    }

    @Test
    fun edit_ofAVowThatIsGone_closesThePage() = runTest(dispatcher) {
        assertTrue(newVowViewModel(SavedStateHandle(mapOf("vowId" to 9L))).state.value.isSaved)
    }

    /** The form of a vow under way since day 1, on day 5. */
    private fun underWay(vow: Vow = this.vow) = vow.toForm().copy(isEditing = true, original = vow)
    private val dayFive = LocalDate(2026, 12, 5)

    @Test
    fun edit_keepsTheFirstDayUntilItCannotGoOn() {
        val form = underWay()
        assertEquals(listOf(start, false), listOf(form.startDay(dayFive), form.beginsAgain(dayFive)))
        val monthly = form.copy(terms = form.terms.copy(choice = RhythmChoice.MONTH), length = "3")
        assertEquals(listOf(dayFive, true), listOf(monthly.startDay(dayFive), monthly.beginsAgain(dayFive)))
        // While something is missing nothing is decided yet.
        val unfinished = monthly.copy(terms = monthly.terms.copy(hasMonthDay = true))
        assertEquals(listOf(start, false), listOf(unfinished.startDay(dayFive), unfinished.beginsAgain(dayFive)))
        assertEquals(1, unfinished.shortestLength(dayFive))

        val moved = form.copy(terms = form.terms.startingOn(dayFive, dayFive))
        assertTrue(moved.beginsAgain(dayFive))
        assertEquals(1, moved.shortestLength(dayFive))
    }

    @Test
    fun edit_cannotEndBeforeToday() {
        val form = underWay()
        assertFalse(form.copy(length = "4").canBegin(dayFive))
        assertTrue(form.copy(length = "5").canBegin(dayFive))

        val once = underWay(vow.copy(rhythm = VowRhythm.Once(), length = 10))
        assertTrue(once.canBegin(dayFive))
        val past = once.copy(terms = once.terms.copy(lastDay = LocalDate(2026, 12, 4)))
        assertFalse(past.canBegin(dayFive))
        assertTrue(past.terms.isLastDayWrong(dayFive, start))
    }

    @Test
    fun edit_ofANumber_beginsAgainOnlyWithoutOne() {
        val form = underWay(vow.copy(actions = emptyList(), rhythm = VowRhythm.Once(VowTarget(700, "verses"))))
        val byItself = form.copy(terms = form.terms.copy(countsJapa = true))
        assertEquals(listOf(dayFive, false), listOf(byItself.startDay(dayFive), byItself.beginsAgain(dayFive)))
        assertTrue(form.copy(terms = form.terms.copy(hasTarget = false)).beginsAgain(dayFive))
    }

    /** The form warns that the vow begins again exactly when saving it takes away what there is of it. */
    @Test
    fun edit_warnsExactlyWhenSavingBeginsAgain() {
        val ticked = vow.copy(done = mapOf(start to setOf(0)))
        val number = vow.copy(
            actions = emptyList(),
            rhythm = VowRhythm.Once(VowTarget(700, "verses")),
            amounts = mapOf(start to 20),
        )
        val changes = mapOf<String, NewVowState.() -> NewVowState>(
            "nothing" to { this },
            "name" to { copy(name = "Evening") },
            "length" to { copy(length = "40") },
            "restart rule" to { copy(restartOnMiss = true) },
            "a later first day" to { copy(terms = terms.startingOn(LocalDate(2026, 12, 10), dayFive)) },
            "days of the week" to {
                copy(terms = terms.copy(choice = RhythmChoice.WEEK, weekdays = setOf(DayOfWeek.SATURDAY)))
            },
            "months" to { copy(terms = terms.copy(choice = RhythmChoice.MONTH), length = "3") },
            "by a date" to { copy(terms = byADate(hasTarget = false)) },
            "a number" to { copy(terms = byADate(hasTarget = true)) },
            "a number of japa" to { copy(terms = byADate(hasTarget = true).copy(countsJapa = true)) },
        )
        listOf(ticked, number).forEach { before ->
            // A number has no actions, and any other rhythm needs one.
            val form = underWay(before).copy(actions = listOf("Lamp"))
            val warned = changes.mapValues { (_, change) -> form.change().beginsAgain(dayFive) }
            val emptied = changes.mapValues { (_, change) ->
                val new = checkNotNull(form.change().toVow(dayFive))
                val saved = before.editedTo(new, origins = listOf(0), dayFive, recordedJapa = emptyMap())
                // Days before today can also be kept as marks.
                saved.done.isEmpty() && saved.past.marks.isEmpty() && saved.amounts.isEmpty()
            }
            assertEquals(emptied, warned)
            assertEquals(setOf(true, false), warned.values.toSet())
        }
    }

    private fun NewVowState.byADate(hasTarget: Boolean) = terms.copy(
        choice = RhythmChoice.DATE,
        hasTarget = hasTarget,
        amount = "700",
        unit = "verses",
        lastDay = LocalDate(2026, 12, 21),
    )

    private fun NewVowViewModel.changeTerms(change: VowTerms.() -> VowTerms) =
        onIntent(NewVowIntent.ChangeTerms(state.value.terms.change()))

    @Test
    fun form_makesAWeeklyVow() = runTest(dispatcher) {
        val vm = filledIn()
        vm.changeTerms { copy(choice = RhythmChoice.WEEK) }
        // Today's weekday, and a length that makes sense in weeks.
        assertEquals(setOf(DayOfWeek.TUESDAY), vm.state.value.terms.weekdays)
        assertEquals("8", vm.state.value.length)
        vm.onIntent(NewVowIntent.ChangeLength("53"))
        assertFalse(vm.canBegin())
        vm.onIntent(NewVowIntent.ChangeLength("16"))
        vm.changeTerms { copy(weekdays = setOf(DayOfWeek.MONDAY)) }
        vm.onIntent(NewVowIntent.SetRestartOnMiss(true))
        vm.onIntent(NewVowIntent.Begin)
        val rhythm = VowRhythm.Weekly(setOf(DayOfWeek.MONDAY))
        assertEquals(listOf(vow.copy(id = 1, length = 16, restartOnMiss = true, rhythm = rhythm)), vows.vows.value)
    }

    @Test
    fun form_makesAMonthlyVow() = runTest(dispatcher) {
        val vm = filledIn()
        vm.changeTerms { copy(choice = RhythmChoice.MONTH) }
        assertEquals(VowRhythm.Monthly(null), vm.state.value.toVow(start)?.rhythm)
        vm.changeTerms { copy(hasMonthDay = true) }
        assertFalse(vm.canBegin())
        vm.changeTerms { copy(monthDay = "32") }
        assertFalse(vm.canBegin())
        vm.changeTerms { copy(monthDay = "1st5", firstDay = LocalDate(2027, 1, 1)) }
        vm.onIntent(NewVowIntent.Begin)
        assertEquals(
            listOf(vow.copy(id = 1, length = 3, startDay = LocalDate(2027, 1, 1), rhythm = VowRhythm.Monthly(15))),
            vows.vows.value,
        )
    }

    @Test
    fun form_makesAVowWithADate() = runTest(dispatcher) {
        val vm = filledIn()
        vm.onIntent(NewVowIntent.SetRestartOnMiss(true))
        vm.changeTerms { copy(choice = RhythmChoice.DATE) }
        assertFalse(vm.canBegin())
        vm.changeTerms { copy(lastDay = LocalDate(2026, 12, 10)) }
        assertTrue(vm.canBegin())
        vm.onIntent(NewVowIntent.Begin)
        assertEquals(listOf(vow.copy(id = 1, length = 10, rhythm = VowRhythm.Once())), vows.vows.value)
    }

    @Test
    fun form_makesANumberInsteadOfActions() = runTest(dispatcher) {
        val vm = newVowViewModel()
        vm.onIntent(NewVowIntent.ChangeName("Morning"))
        vm.changeTerms { copy(choice = RhythmChoice.DATE, hasTarget = true, lastDay = start) }
        vm.changeTerms { copy(amount = "0", unit = " verses ") }
        assertFalse(vm.canBegin())
        vm.changeTerms { copy(amount = "700") }
        val verses = VowRhythm.Once(VowTarget(700, "verses"))
        assertEquals(
            vow.copy(actions = emptyList(), length = 1, rhythm = verses),
            vm.state.value.toVow(start),
        )
        vm.changeTerms { copy(unit = " ") }
        assertFalse(vm.canBegin())
        vm.changeTerms { copy(countsJapa = true) }
        val japa = VowRhythm.Once(VowTarget(700, unit = null))
        assertEquals(vow.copy(actions = emptyList(), length = 1, rhythm = japa), vm.state.value.toVow(start))
    }

    @Test
    fun form_cannotBeginOnceItsLastDayHasPassed() = runTest(dispatcher) {
        val vm = filledIn()
        vm.changeTerms { copy(choice = RhythmChoice.DATE, lastDay = LocalDate(2026, 12, 3)) }
        assertTrue(vm.canBegin())
        returnAfter(days = 3)
        assertFalse(vm.canBegin())
        vm.onIntent(NewVowIntent.Begin)
        assertTrue(vows.vows.value.isEmpty())
    }

    @Test
    fun form_dropsALastDayThatDoesNotGoWithTheFirst() {
        val terms = VowTerms(RhythmChoice.DATE, firstDay = LocalDate(2030, 1, 1), lastDay = LocalDate(2036, 12, 1))
        assertEquals(terms.copy(firstDay = null, lastDay = null), terms.startingOn(start, start))
        val later = LocalDate(2026, 12, 6)
        assertEquals(terms.copy(firstDay = later), terms.startingOn(later, start))
        assertNull(terms.startingOn(LocalDate(2036, 12, 2), start).lastDay)
    }

    @Test
    fun form_neverStartsInThePast() = runTest(dispatcher) {
        val vm = filledIn()
        vm.changeTerms { copy(firstDay = LocalDate(2026, 12, 3)) }
        // It was open for a few days.
        assertEquals(LocalDate(2026, 12, 5), vm.state.value.toVow(LocalDate(2026, 12, 5))?.startDay)
        vm.changeTerms { copy(choice = RhythmChoice.DATE, lastDay = LocalDate(2026, 12, 4)) }
        assertNull(vm.state.value.toVow(LocalDate(2026, 12, 5)))
    }

    @Test
    fun form_keepsItsTermsAfterTheSystemClosedTheApp() = runTest(dispatcher) {
        val saved = SavedStateHandle()
        val terms = VowTerms(
            RhythmChoice.DATE,
            weekdays = setOf(DayOfWeek.SUNDAY),
            hasTarget = true,
            amount = "700",
            unit = "verses",
            firstDay = LocalDate(2026, 12, 3),
            lastDay = LocalDate(2027, 3, 6),
        )
        newVowViewModel(saved).onIntent(NewVowIntent.ChangeTerms(terms))
        assertEquals(terms, newVowViewModel(saved).state.value.terms)
    }

    @Test
    fun anAmount_isSavedForItsDay() = runTest(dispatcher) {
        vows.create(vow.copy(actions = emptyList(), rhythm = VowRhythm.Once(VowTarget(700, "verses"))))
        val vm = backgroundScope.listViewModel()
        vm.onIntent(SankalpaIntent.SetAmount(vm.state.value.active.single().vow, start, 12))
        assertEquals(mapOf(start to 12), vm.state.value.active.single().vow.amounts)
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
