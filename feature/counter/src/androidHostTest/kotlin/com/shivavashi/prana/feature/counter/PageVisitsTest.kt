package com.shivavashi.prana.feature.counter

import androidx.lifecycle.SavedStateHandle
import com.shivavashi.prana.domain.repository.SettingsRepository
import com.shivavashi.prana.domain.usecase.CompleteReachedCountsUseCase
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.feature.counter.common.UiError
import com.shivavashi.prana.feature.counter.common.Undoable
import com.shivavashi.prana.feature.counter.detail.CounterDialog
import com.shivavashi.prana.feature.counter.detail.CounterIntent
import com.shivavashi.prana.feature.counter.list.CountListIntent
import com.shivavashi.prana.feature.counter.list.ListDialog
import com.shivavashi.prana.feature.counter.list.ListNotice
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.testing.FakeClock
import com.shivavashi.prana.testing.FakeCountsRepository
import com.shivavashi.prana.testing.FakeGroupsRepository
import com.shivavashi.prana.testing.FakeSettingsRepository
import com.shivavashi.prana.testing.Readers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** What the list, a group's page and the counter do while they aren't open, and what is there when the user returns. */
@OptIn(ExperimentalCoroutinesApi::class)
class PageVisitsTest {

    private val repository = FakeCountsRepository()
    private val groups = FakeGroupsRepository(repository)
    private val currentDay = CurrentDay(FakeClock(LocalDate(2026, 11, 27))) { TimeZone.UTC }
    private val readers = Readers()
    private val settings = FakeSettingsRepository()
    private val watched = object : SettingsRepository by settings {
        override fun observe() = readers.count(settings.observe())
    }
    private val feature = CounterFeature(repository, groups, watched, currentDay)
    private val dispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.open(state: StateFlow<*>): Job = state.launchIn(backgroundScope)

    /** Long enough for the page to stop reading. */
    private fun TestScope.leave(visit: Job) {
        visit.cancel()
        advanceTimeBy(6.seconds)
        runCurrent()
    }

    @Test
    fun pages_readOnlyWhileTheyAreOpen() = runTest(dispatcher) {
        repository.create("Gayatri", null)
        groups.create(GroupInput("Navaratri", null, 100, null, setOf(1)))
        listOf(feature.list().state, feature.group(1).state, feature.counter(1).state).forEach { state ->
            assertEquals(0, readers.now)
            val visit = open(state)
            assertTrue(readers.now > 0)
            visit.cancel()
            advanceTimeBy(4.seconds)
            assertTrue(readers.now > 0, "stopped although only the phone was turned")
            advanceTimeBy(2.seconds)
            assertEquals(0, readers.now)
        }
    }

    @Test
    fun counter_neverPulsesForWhatChangedWhileItWasClosed() = runTest(dispatcher) {
        repository.create("Gayatri", null)
        repository.setDone(1, 107)
        val vm = feature.counter(1)
        val visit = open(vm.state)
        vm.onIntent(CounterIntent.Increment)
        assertEquals(1 to 0, vm.state.value.run { malaPulses to quarterPulses })
        leave(visit)
        repository.setDone(1, 216 + 26)

        val second = open(vm.state)
        assertEquals(242, vm.state.value.count?.done)
        assertEquals(1 to 0, vm.state.value.run { malaPulses to quarterPulses })
        // Opening it again without a change does nothing either.
        leave(second)
        open(vm.state)
        assertEquals(1 to 0, vm.state.value.run { malaPulses to quarterPulses })
        vm.onIntent(CounterIntent.Increment)
        assertEquals(1 to 1, vm.state.value.run { malaPulses to quarterPulses })
        repeat(81) { vm.onIntent(CounterIntent.Increment) }
        assertEquals(2 to 3, vm.state.value.run { malaPulses to quarterPulses })
    }

    @Test
    fun counter_keepsAPulseFromJustBeforeAShortBreak() = runTest(dispatcher) {
        repository.create("Gayatri", null)
        repository.setDone(1, 107)
        val vm = feature.counter(1)
        val visit = open(vm.state)
        val visits = vm.state.value.visits
        visit.cancel()
        vm.onIntent(CounterIntent.Increment)
        advanceTimeBy(1.seconds)
        open(vm.state)
        assertEquals(1, vm.state.value.malaPulses)
        assertEquals(visits, vm.state.value.visits)
    }

    @Test
    fun counter_saysWhenItIsANewVisit() = runTest(dispatcher) {
        repository.create("Gayatri", null)
        val vm = feature.counter(1)
        val visit = open(vm.state)
        vm.onIntent(CounterIntent.Increment)
        assertEquals(1, vm.state.value.visits)
        leave(visit)
        open(vm.state)
        assertEquals(2, vm.state.value.visits)
    }

    @Test
    fun counter_leavesEyesClosedWhenTheCountWasLockedMeanwhile() = runTest(dispatcher) {
        repository.create("Gayatri", 1)
        val vm = feature.counter(1)
        val visit = open(vm.state)
        vm.onIntent(CounterIntent.Increment)
        vm.onIntent(CounterIntent.OpenEyesClosed)
        leave(visit)
        open(vm.state).also { assertTrue(vm.state.value.isEyesClosed) }.let { leave(it) }
        CompleteReachedCountsUseCase(repository)()
        open(vm.state)
        assertFalse(vm.state.value.isEyesClosed)
    }

    @Test
    fun counter_keepsItsDialogAndTheErrorOfASaveThatEndedAfterLeaving() = runTest(dispatcher) {
        repository.create("Gayatri", null)
        val vm = feature.counter(1)
        val visit = open(vm.state)
        vm.onIntent(CounterIntent.OpenDialog(CounterDialog.Settings))
        leave(visit)
        repository.failWrites = true
        vm.onIntent(CounterIntent.Increment)
        open(vm.state)
        assertEquals(CounterDialog.Settings, vm.state.value.dialog)
        assertEquals(UiError.Storage, vm.state.value.error)
    }

    @Test
    fun list_keepsWhatItHadToShow() = runTest(dispatcher) {
        repository.create("Gayatri", null)
        val gayatri = repository.counts.single()
        val vm = feature.list()
        val visit = open(vm.state)
        vm.onIntent(CountListIntent.Delete(gayatri))
        vm.onIntent(CountListIntent.NewCount())
        vm.onIntent(CountListIntent.OpenGroupLink("hello"))
        vm.onIntent(CountListIntent.OpenDialog(ListDialog.GlobalSettings))
        repository.failWrites = true
        vm.onIntent(CountListIntent.Shown)
        leave(visit)
        open(vm.state)
        val state = vm.state.value
        assertEquals(Undoable.Deleted(gayatri), state.undoable)
        assertEquals(2L, state.openCountId)
        assertEquals(ListNotice.NotALink, state.notice)
        assertEquals(ListDialog.GlobalSettings, state.dialog)
        assertEquals(UiError.Storage, state.error)

        repository.failWrites = false
        vm.onIntent(CountListIntent.Undo)
        assertTrue(gayatri in vm.state.value.counts)
    }

    // --- After the system closed the app: a new ViewModel gets what the old one saved. ---

    @Test
    fun listAndGroupPage_openTheGroupFormAgain() = runTest(dispatcher) {
        groups.create(GroupInput("Navaratri", null, 100, null, emptySet()))
        listOf(ListDialog.NewGroup(setOf(4, 7)), ListDialog.NewGroup(), ListDialog.EditGroup(1)).forEach { form ->
            val listSaved = SavedStateHandle()
            feature.list(listSaved).onIntent(CountListIntent.OpenDialog(form))
            val list = feature.list(listSaved).also { open(it.state) }
            assertEquals<ListDialog?>(form, list.state.value.dialog)

            val groupSaved = SavedStateHandle()
            feature.group(1, groupSaved).onIntent(CountListIntent.OpenDialog(form))
            val group = feature.group(1, groupSaved).also { open(it.state) }
            assertEquals<ListDialog?>(form, group.state.value.dialog)
            group.onIntent(CountListIntent.DismissDialog)
            assertNull(feature.group(1, groupSaved).also { open(it.state) }.state.value.dialog)
        }
    }

    @Test
    fun counter_opensItsDialogAgain() = runTest(dispatcher) {
        repository.create("Gayatri", null)
        val saved = SavedStateHandle()
        feature.counter(1, saved).onIntent(CounterIntent.OpenDialog(CounterDialog.NewGroup))
        val vm = feature.counter(1, saved).also { open(it.state) }
        assertEquals(CounterDialog.NewGroup, vm.state.value.dialog)
        vm.onIntent(CounterIntent.CreateGroup(GroupInput("Yearly", null, 1000, null, emptySet())))
        assertNull(feature.counter(1, saved).also { open(it.state) }.state.value.dialog)
    }
}
