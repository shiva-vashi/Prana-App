package com.shivavashi.prana.feature.counter

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.domain.repository.SettingsRepository
import com.shivavashi.prana.domain.usecase.CompleteReachedCountsUseCase
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.feature.counter.common.UiError
import com.shivavashi.prana.feature.counter.common.Undoable
import com.shivavashi.prana.feature.counter.detail.CountGroupsIntent
import com.shivavashi.prana.feature.counter.detail.CounterDialog
import com.shivavashi.prana.feature.counter.detail.CounterIntent
import com.shivavashi.prana.feature.counter.list.CountListIntent
import com.shivavashi.prana.feature.counter.list.ListDialog
import com.shivavashi.prana.feature.counter.list.ListNotice
import com.shivavashi.prana.model.CountSettings
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.model.SharedGroup
import com.shivavashi.prana.model.SortField
import com.shivavashi.prana.model.SortOption
import com.shivavashi.prana.testing.FakeClock
import com.shivavashi.prana.testing.FakeCountsRepository
import com.shivavashi.prana.testing.FakeGroupsRepository
import com.shivavashi.prana.testing.FakeSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days

@OptIn(ExperimentalCoroutinesApi::class)
class CounterViewModelsTest {

    private val repository = FakeCountsRepository()
    private val groups = FakeGroupsRepository(repository)
    private val settings = FakeSettingsRepository()
    private val clock = FakeClock(LocalDate(2026, 11, 27))
    private val currentDay = CurrentDay(clock) { TimeZone.UTC }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        pages.cancel()
        Dispatchers.resetMain()
    }

    /** Every page is open for the whole test. */
    private val pages = CoroutineScope(Dispatchers.Unconfined)
    private val feature = CounterFeature(repository, groups, settings, currentDay)

    private fun listVm(saveTo: SettingsRepository = settings) =
        feature.list(saveTo = saveTo).also { it.state.launchIn(pages) }

    private fun counterVm(id: Long) = feature.counter(id).also { it.state.launchIn(pages) }

    private fun input(name: String, target: Int, date: LocalDate? = null, counts: Set<Long> = emptySet()) =
        GroupInput(name, description = null, target = target, targetDate = date, countIds = counts)

    @Test
    fun reachedCountLocksOnlyAfterReturningToList() = runTest {
        val list = listVm()
        repository.create("Gayatri", 3)
        repository.create("Open", 10)
        val counter = counterVm(1)
        repeat(4) { counter.onIntent(CounterIntent.Increment) } // past the goal is fine while counting
        assertEquals(4, repository.counts.first { it.id == 1L }.done)

        list.onIntent(CountListIntent.Shown)
        counter.onIntent(CounterIntent.Increment)
        list.onIntent(CountListIntent.ConfirmReset(repository.counts.first { it.id == 1L }))

        val done = repository.counts.first { it.id == 1L }
        assertTrue(done.isCompleted)
        assertEquals(4, done.done)
        assertFalse(repository.counts.first { it.id == 2L }.isCompleted)
    }

    @Test
    fun reachedCountLocksAlsoAfterReturningToItsGroup() = runTest {
        repository.create("Gayatri", 3)
        groups.create(input("Navaratri", 1000, counts = setOf(1)))
        val group = feature.group(1).also { it.state.launchIn(pages) }
        val counter = counterVm(1)
        repeat(3) { counter.onIntent(CounterIntent.Increment) }
        assertFalse(repository.counts.single().isCompleted)

        group.onIntent(CountListIntent.Shown)
        counter.onIntent(CounterIntent.Increment)

        assertTrue(repository.counts.single().isCompleted)
        assertEquals(3, repository.counts.single().done)
    }

    @Test
    fun groupCountsFullTotalOfItsCounts() = runTest {
        val list = listVm()
        repository.create("Gayatri", null)
        repository.setDone(1, 100)
        list.onIntent(CountListIntent.SaveGroup(null, input("Navaratri", 1000, counts = setOf(1))))
        val counter = counterVm(1)
        repeat(5) { counter.onIntent(CounterIntent.Increment) }
        val group = list.state.value.overview.groups.single()
        assertEquals(105, group.done)
        assertEquals(listOf("Navaratri"), counter.state.value.memberGroups.map { it.group.name })
        assertTrue(list.state.value.overview.ungrouped.isEmpty())
    }

    @Test
    fun countInTwoGroupsFeedsBoth() = runTest {
        val list = listVm()
        repository.create("Gayatri", null)
        list.onIntent(CountListIntent.SaveGroup(null, input("A", 10)))
        list.onIntent(CountListIntent.SaveGroup(null, input("B", 10)))
        list.onIntent(CountListIntent.SaveCountGroups(1, setOf(1, 2)))
        repeat(3) { counterVm(1).onIntent(CounterIntent.Increment) }
        assertEquals(listOf(3, 3), list.state.value.overview.groups.map { it.done })
        // Removing from B takes its japa out of B; adding back brings it all back.
        list.onIntent(CountListIntent.SaveCountGroups(1, setOf(1)))
        assertEquals(listOf(3, 0), list.state.value.overview.groups.map { it.done })
        list.onIntent(CountListIntent.SaveCountGroups(1, setOf(1, 2)))
        assertEquals(listOf(3, 3), list.state.value.overview.groups.map { it.done })
    }

    @Test
    fun completedAndEndedGroupsMoveToCompleted() = runTest {
        val list = listVm()
        repository.create("Gayatri", null)
        list.onIntent(CountListIntent.SaveGroup(null, input("Done", 2, counts = setOf(1))))
        list.onIntent(CountListIntent.SaveGroup(null, input("Late", 100, date = LocalDate(2026, 11, 1))))
        list.onIntent(CountListIntent.SaveGroup(null, input("Open", 100, date = LocalDate(2026, 12, 6))))
        repeat(2) { counterVm(1).onIntent(CounterIntent.Increment) }
        val overview = list.state.value.overview
        assertEquals(listOf("Open"), overview.groups.map { it.group.name })
        assertEquals(listOf("Done", "Late"), overview.completed.map { it.group.name })
        val open = overview.groups.single()
        assertEquals(9, open.daysLeft)
        assertEquals(10, open.dailyPace) // 100 over 10 days including today
    }

    @Test
    fun aNewDay_movesDaysLeftAndPaceOnTheListAndTheCounter() = runTest {
        val list = listVm()
        repository.create("Gayatri", null)
        list.onIntent(CountListIntent.SaveGroup(null, input("G", 100, date = LocalDate(2026, 11, 28), setOf(1))))
        val counter = counterVm(1)
        fun shown() = listOf(list.state.value.group(1), counter.state.value.memberGroups.single())
            .map { it?.daysLeft to it?.dailyPace }
        assertEquals(listOf<Pair<Int?, Int?>>(1 to 50, 1 to 50), shown())

        clock.time += 1.days
        backgroundScope.launch { currentDay.follow() }
        runCurrent()
        assertEquals(listOf<Pair<Int?, Int?>>(0 to 100, 0 to 100), shown())
    }

    @Test
    fun resetAndDeleteGroup() = runTest {
        val list = listVm()
        repository.create("Gayatri", null)
        repository.create("Hanuman", null)
        list.onIntent(CountListIntent.SaveGroup(null, input("G", 100, counts = setOf(1, 2))))
        repeat(4) { counterVm(1).onIntent(CounterIntent.Increment) }
        list.onIntent(CountListIntent.ConfirmResetGroup(1))
        assertEquals(0, list.state.value.overview.groups.single().done)
        assertEquals(0, repository.counts.first { it.id == 1L }.done)
        list.onIntent(CountListIntent.DeleteGroup(1, deleteCounts = false))
        assertEquals(2, list.state.value.overview.ungrouped.size)
        list.onIntent(CountListIntent.SaveGroup(null, input("H", 100, counts = setOf(2))))
        list.onIntent(CountListIntent.DeleteGroup(2, deleteCounts = true))
        assertEquals(listOf("Gayatri"), list.state.value.counts.map { it.title })
    }

    @Test
    fun newCountFromGroupMenuIsEnrolled() = runTest {
        val list = listVm()
        list.onIntent(CountListIntent.SaveGroup(null, input("Navaratri", 100)))
        list.onIntent(CountListIntent.NewCount(groupId = 1))
        val group = list.state.value.overview.groups.single()
        assertEquals(1, group.counts.size)
        assertEquals(0, group.done)
        assertTrue(list.state.value.overview.ungrouped.isEmpty())
        assertEquals(group.counts.single().id, list.state.value.openCountId)
    }

    @Test
    fun newCountIsCreatedWithDefaultsAndOpened() = runTest {
        val list = listVm()
        val dated = input("Navaratri", 100).copy(targetDate = LocalDate(2026, 12, 6))
        list.onIntent(CountListIntent.SaveGroup(null, dated))
        list.onIntent(CountListIntent.NewCount())
        list.onIntent(CountListIntent.NewCount(groupId = 1))
        val (plain, inGroup) = repository.counts
        assertNull(plain.goal)
        assertEquals(10, inGroup.goal) // 100 over the 10 days to Dec 6, counting today
        // The phone's own date and time, which is already the next day where it is.
        assertEquals("2026-11-28T03:35", plain.title)
        assertEquals("2026-11-28T03:35_1", inGroup.title)
        assertEquals(inGroup.id, list.state.value.openCountId)
        list.onIntent(CountListIntent.CountOpened)
        assertNull(list.state.value.openCountId)
    }

    @Test
    fun newCountThatCannotBeSaved_isReportedAndNotOpened() = runTest {
        val list = listVm()
        list.onIntent(CountListIntent.SaveGroup(null, input("Navaratri", 100)))
        repository.failWrites = true
        list.onIntent(CountListIntent.NewCount(groupId = 1))
        assertEquals(UiError.Storage, list.state.value.error)
        assertNull(list.state.value.openCountId)
        assertTrue(list.state.value.counts.isEmpty())
    }

    @Test
    fun groupLink_addsTheGroupOnlyOnceTheUserAgrees() = runTest {
        val list = listVm()
        val link = "Join: prana://group?n=Navaratri%20Japa&t=100000&d=2026-12-06&s=For%20family"
        list.onIntent(CountListIntent.OpenGroupLink(link))
        val shared = SharedGroup("Navaratri Japa", "For family", 100_000, LocalDate(2026, 12, 6))
        assertEquals(ListDialog.AddSharedGroup(shared), list.state.value.dialog)
        assertEquals(emptyList(), groups.groups)
        list.onIntent(CountListIntent.DismissDialog)
        assertEquals(emptyList(), groups.groups)

        list.onIntent(CountListIntent.OpenGroupLink(link))
        list.onIntent(CountListIntent.AddSharedGroup(shared))
        assertNull(list.state.value.dialog)
        assertEquals(ListNotice.GroupAdded("Navaratri Japa"), list.state.value.notice)
        val group = groups.groups.single()
        assertEquals(shared, SharedGroup(group.name, group.description, group.target, group.targetDate))
    }

    @Test
    fun groupLink_isRefusedForAGroupThatExistsAndForOtherText() = runTest {
        val list = listVm()
        list.onIntent(CountListIntent.SaveGroup(null, input("Navaratri", 100)))
        list.onIntent(CountListIntent.OpenGroupLink("prana://group?n=navaratri&t=100"))
        assertEquals(ListNotice.GroupExists("navaratri"), list.state.value.notice)
        list.onIntent(CountListIntent.OpenGroupLink("hello"))
        assertEquals(ListNotice.NotALink, list.state.value.notice)
        assertNull(list.state.value.dialog)
        assertEquals(1, groups.groups.size)
    }

    @Test
    fun groupLink_tellsWhenTheGroupCannotBeSaved() = runTest {
        val list = listVm()
        groups.failWrites = true
        list.onIntent(CountListIntent.AddSharedGroup(SharedGroup("Ekadashi", null, 1008, null)))
        assertNotNull(list.state.value.error)
        assertNull(list.state.value.notice)
    }

    @Test
    fun createGroupFromCounterEnrollsCount() = runTest {
        repository.create("Gayatri", null)
        val counter = counterVm(1)
        feature.countGroups(1).onIntent(CountGroupsIntent.CreateGroup(input("Yearly", 100000)))
        assertEquals(listOf("Yearly"), counter.state.value.memberGroups.map { it.group.name })
    }

    @Test
    fun createRenameAndSort() = runTest {
        val vm = listVm()
        repository.create("Gayatri", 108)
        repository.create("Arunachala", null)
        vm.onIntent(CountListIntent.Rename(1, "Gayatri Mantra"))
        vm.onIntent(CountListIntent.SetSort(SortOption(SortField.TITLE, descending = false)))
        assertEquals(listOf("Arunachala", "Gayatri Mantra"), vm.state.value.counts.map { it.title })
        assertEquals(SortField.TITLE, vm.state.value.settings.sort.field)
    }

    @Test
    fun deleteThenUndoRestores() = runTest {
        val vm = listVm()
        repository.create("Gayatri", null)
        val count = vm.state.value.counts.single()
        vm.onIntent(CountListIntent.Delete(count))
        assertTrue(vm.state.value.counts.isEmpty())
        assertEquals(Undoable.Deleted(count), vm.state.value.undoable)
        vm.onIntent(CountListIntent.Undo)
        assertEquals(listOf(count), vm.state.value.counts)
        assertNull(vm.state.value.undoable)
    }

    @Test
    fun resetFromListZeroesCount() = runTest {
        val vm = listVm()
        repository.create("Gayatri", null)
        repository.setDone(1, 40)
        vm.onIntent(CountListIntent.ConfirmReset(repository.counts.first { it.id == 1L }))
        assertEquals(0, vm.state.value.counts.single().done)
    }

    @Test
    fun resetFromList_canBeUndone_keepingWhatWasCountedSince() = runTest {
        val vm = listVm()
        repository.create("Gayatri", null)
        repository.setDone(1, 40)
        vm.onIntent(CountListIntent.ConfirmReset(repository.counts.single()))
        repository.adjust(1, 2)
        vm.onIntent(CountListIntent.Undo)
        assertEquals(42, repository.counts.single().done)
        assertNull(vm.state.value.undoable)
    }

    @Test
    fun resetFromList_canBeUndone_afterTheCountReachedItsGoal() = runTest {
        val vm = listVm()
        repository.create("Gayatri", 3)
        repository.setDone(1, 2)
        vm.onIntent(CountListIntent.ConfirmReset(repository.counts.single()))
        repository.adjust(1, 3)
        vm.onIntent(CountListIntent.Shown)
        assertTrue(repository.counts.single().isCompleted)
        vm.onIntent(CountListIntent.Undo)
        assertEquals(5, repository.counts.single().done)
    }

    @Test
    fun delete_offersNoUndo_whenItFailed() = runTest {
        val vm = listVm()
        repository.create("Gayatri", null)
        repository.failWrites = true
        vm.onIntent(CountListIntent.Delete(repository.counts.single()))
        assertNull(vm.state.value.undoable)
        assertEquals(UiError.Storage, vm.state.value.error)
    }

    @Test
    fun resetFromCounter_canBeUndoneOnce() = runTest {
        repository.create("Gayatri", null)
        repository.setDone(1, 108)
        val counter = counterVm(1)
        counter.onIntent(CounterIntent.ConfirmReset)
        assertEquals(0, repository.counts.single().done)
        repeat(2) { counter.onIntent(CounterIntent.UndoReset) }
        assertEquals(108, repository.counts.single().done)
        assertNull(counter.state.value.undoable)
        // It is no counting, so nothing vibrates for it.
        assertEquals(0, counter.state.value.malaPulses)
    }

    @Test
    fun reset_offersNoUndo_whenItFailedOrHadNothingToReset() = runTest {
        val vm = listVm()
        repository.create("Gayatri", null)
        val counter = counterVm(1)
        vm.onIntent(CountListIntent.ConfirmReset(repository.counts.single()))
        counter.onIntent(CounterIntent.ConfirmReset)
        assertNull(vm.state.value.undoable)
        assertNull(counter.state.value.undoable)

        repository.setDone(1, 40)
        repository.failWrites = true
        vm.onIntent(CountListIntent.ConfirmReset(repository.counts.single()))
        counter.onIntent(CounterIntent.ConfirmReset)
        assertNull(vm.state.value.undoable)
        assertNull(counter.state.value.undoable)
        assertEquals(UiError.Storage, counter.state.value.error)
    }

    @Test
    fun globalSettingsFlowToCountsUsingDefault() = runTest {
        repository.create("Gayatri", 108)
        val list = listVm()
        list.onIntent(
            CountListIntent.SaveGlobalSettings(CounterSettings(CounterViewMode.CLASSIC, sound = false, haptics = true)),
        )
        val counter = counterVm(1)
        assertEquals(CounterViewMode.CLASSIC, counter.state.value.view)
        assertFalse(counter.state.value.sound)
        // A per-count override wins over the default.
        counter.onIntent(
            CounterIntent.SaveSettings(
                CountSettings(goal = 108, view = CounterViewMode.BIG_MINUS, sound = true, haptics = null),
            ),
        )
        assertEquals(CounterViewMode.BIG_MINUS, counter.state.value.view)
        assertTrue(counter.state.value.sound)
    }

    @Test
    fun globalSettings_saveScreenOnButKeepTheSort() = runTest {
        val list = listVm()
        val sort = SortOption(SortField.TITLE, descending = false)
        list.onIntent(CountListIntent.SetSort(sort))

        list.onIntent(
            CountListIntent.SaveGlobalSettings(CounterSettings(keepScreenOn = false)),
        )

        assertEquals(
            CounterSettings(sort = sort, keepScreenOn = false),
            list.state.value.settings,
        )
    }

    @Test
    fun sortAndSettings_changeOnlyTheirOwnFieldsOfWhatIsStored() = runTest {
        val gate = Channel<Unit>()
        val slow = object : SettingsRepository by settings {
            override suspend fun update(change: (CounterSettings) -> CounterSettings): Outcome<Unit> {
                gate.receive()
                return settings.update(change)
            }
        }
        val list = listVm(slow)
        val sort = SortOption(SortField.TITLE, descending = false)
        // Both are made before either is saved, so both start from the same settings on screen.
        list.onIntent(CountListIntent.SetSort(sort))
        list.onIntent(CountListIntent.SaveGlobalSettings(CounterSettings(sound = false)))
        list.onIntent(CountListIntent.SetSort(sort.copy(descending = true)))
        repeat(3) { gate.send(Unit) }

        assertEquals(
            CounterSettings(sound = false, sort = sort.copy(descending = true)),
            list.state.value.settings,
        )
    }

    @Test
    fun countingUpToAMala_pulsesOncePerMala() = runTest {
        repository.create("Gayatri", null)
        repository.setDone(1, 107)
        val vm = counterVm(1)
        assertEquals(0, vm.state.value.malaPulses)
        vm.onIntent(CounterIntent.Increment)
        assertEquals(1, vm.state.value.malaPulses)
        vm.onIntent(CounterIntent.Increment)
        assertEquals(1, vm.state.value.malaPulses)
        repeat(107) { vm.onIntent(CounterIntent.Increment) }
        assertEquals(216, vm.state.value.count!!.done)
        assertEquals(2, vm.state.value.malaPulses)
    }

    @Test
    fun editUndoResetAndOpening_neverPulseAMala() = runTest {
        repository.create("Gayatri", null)
        repository.setDone(1, 216)
        val vm = counterVm(1)
        vm.onIntent(CounterIntent.Increment)
        vm.onIntent(CounterIntent.Decrement)
        vm.onIntent(CounterIntent.Decrement)
        assertEquals(215, vm.state.value.count!!.done)
        vm.onIntent(CounterIntent.SaveDone(216))
        vm.onIntent(CounterIntent.SaveDone(1080))
        vm.onIntent(CounterIntent.ConfirmReset)
        assertEquals(0, vm.state.value.malaPulses)
    }

    @Test
    fun tapThatIsSavedAfterAnEditOrResetWasMade_stillPulsesItsMalaOnce() = runTest {
        val turns = Channel<Unit>()
        val slow = object : CountsRepository by repository {
            override suspend fun adjust(id: Long, delta: Int) = turns.receive().let { repository.adjust(id, delta) }
            override suspend fun setDone(id: Long, done: Int) = turns.receive().let { repository.setDone(id, done) }
            override suspend fun reset(id: Long) = turns.receive().let { repository.reset(id) }
        }
        listOf(CounterIntent.SaveDone(216), CounterIntent.ConfirmReset).forEach { next ->
            val id = (repository.create("Gayatri", null) as Outcome.Success).value
            repository.setDone(id, 107)
            val vm = CounterFeature(slow, groups, settings, currentDay).counter(id).also { it.state.launchIn(pages) }
            // Both are made before either is saved.
            vm.onIntent(CounterIntent.Increment)
            vm.onIntent(next)
            assertEquals(0, vm.state.value.malaPulses, "$next")
            turns.send(Unit)
            assertEquals(108, vm.state.value.count!!.done)
            assertEquals(1, vm.state.value.malaPulses, "$next")
            turns.send(Unit)
            assertEquals(if (next is CounterIntent.SaveDone) next.done else 0, vm.state.value.count!!.done)
            assertEquals(1, vm.state.value.malaPulses, "$next")
        }
    }

    @Test
    fun malaThatAlsoReachesTheGoal_leavesTheVibrationToTheGoal() = runTest {
        repository.create("Gayatri", 108)
        repository.setDone(1, 107)
        val vm = counterVm(1)
        vm.onIntent(CounterIntent.Increment)
        assertTrue(vm.state.value.count!!.isGoalReached)
        assertEquals(0, vm.state.value.malaPulses)
    }

    @Test
    fun malaThatAlsoCompletesAGroup_leavesTheVibrationToTheGroup() = runTest {
        repository.create("Gayatri", null)
        repository.create("Other", null)
        repository.setDone(1, 107)
        repository.setDone(2, 12)
        groups.create(GroupInput("Navaratri", null, 120, null, setOf(1, 2)))
        val vm = counterVm(1)
        vm.onIntent(CounterIntent.Increment)
        assertEquals(108, vm.state.value.count!!.done)
        assertTrue(vm.state.value.memberGroups.single().isCompleted)
        assertEquals(0, vm.state.value.malaPulses)
    }

    @Test
    fun countingUpToAQuarterMala_pulsesAt27And54And81ButNotAt108() = runTest {
        repository.create("Gayatri", null)
        val vm = counterVm(1)
        val pulsedAt = (1..135).filter {
            val before = vm.state.value.quarterPulses
            vm.onIntent(CounterIntent.Increment)
            vm.state.value.quarterPulses > before
        }
        assertEquals(listOf(27, 54, 81, 135), pulsedAt)
        assertEquals(1, vm.state.value.malaPulses)
    }

    @Test
    fun editUndoResetAndOpening_neverPulseAQuarter() = runTest {
        repository.create("Gayatri", null)
        repository.setDone(1, 54)
        val vm = counterVm(1)
        vm.onIntent(CounterIntent.Increment)
        repeat(3) { vm.onIntent(CounterIntent.Decrement) }
        assertEquals(52, vm.state.value.count!!.done)
        vm.onIntent(CounterIntent.SaveDone(54))
        vm.onIntent(CounterIntent.SaveDone(81))
        vm.onIntent(CounterIntent.ConfirmReset)
        assertEquals(0, vm.state.value.quarterPulses)
    }

    @Test
    fun quarterThatAlsoReachesTheGoalOrCompletesAGroup_leavesTheVibrationToThem() = runTest {
        repository.create("Goal", 27)
        repository.create("Grouped", null)
        repository.setDone(1, 26)
        repository.setDone(2, 53)
        groups.create(GroupInput("Navaratri", null, 54, null, setOf(2)))
        listOf(1L, 2L).forEach { id ->
            val vm = counterVm(id)
            vm.onIntent(CounterIntent.Increment)
            assertEquals(0, vm.state.value.quarterPulses, "count $id")
        }
    }

    @Test
    fun eyesClosed_opensAndCloses() = runTest {
        repository.create("Gayatri", null)
        val vm = counterVm(1)
        assertFalse(vm.state.value.isEyesClosed)
        vm.onIntent(CounterIntent.OpenEyesClosed)
        vm.onIntent(CounterIntent.Increment)
        assertTrue(vm.state.value.isEyesClosed)
        vm.onIntent(CounterIntent.CloseEyesClosed)
        assertFalse(vm.state.value.isEyesClosed)
    }

    @Test
    fun eyesClosed_staysOpenPastTheGoalButClosesOnceTheCountIsLocked() = runTest {
        repository.create("Gayatri", 2)
        val vm = counterVm(1)
        vm.onIntent(CounterIntent.OpenEyesClosed)
        repeat(3) { vm.onIntent(CounterIntent.Increment) }
        assertTrue(vm.state.value.isEyesClosed)

        CompleteReachedCountsUseCase(repository)()
        assertFalse(vm.state.value.isEyesClosed)
        vm.onIntent(CounterIntent.OpenEyesClosed)
        assertFalse(vm.state.value.isEyesClosed)

        // Unlocking the count later doesn't bring the dark screen back by itself.
        groups.create(GroupInput("G", null, 10, null, setOf(1)))
        groups.reset(1)
        assertFalse(vm.state.value.count!!.isCompleted)
        assertFalse(vm.state.value.isEyesClosed)
    }

    @Test
    fun eyesClosed_closesWhenTheCountGoesMissing() = runTest {
        repository.create("Gayatri", null)
        val vm = counterVm(1)
        vm.onIntent(CounterIntent.OpenEyesClosed)
        repository.delete(1)
        assertTrue(vm.state.value.isMissing)
        assertFalse(vm.state.value.isEyesClosed)
    }

    @Test
    fun eyesClosed_isNotAvailableForBigMinusWithoutAGoal() = runTest {
        repository.create("Gayatri", null)
        val vm = counterVm(1)
        vm.onIntent(
            CounterIntent.SaveSettings(CountSettings(null, CounterViewMode.BIG_MINUS, sound = null, haptics = null)),
        )
        vm.onIntent(CounterIntent.OpenEyesClosed)
        assertFalse(vm.state.value.isEyesClosed)
        vm.onIntent(
            CounterIntent.SaveSettings(CountSettings(108, CounterViewMode.BIG_MINUS, sound = null, haptics = null)),
        )
        vm.onIntent(CounterIntent.OpenEyesClosed)
        assertTrue(vm.state.value.isEyesClosed)
    }

    @Test
    fun countingPassesGoalAndBigMinusGoesNegative() = runTest {
        repository.create("Gayatri", 2)
        val vm = counterVm(1)
        repeat(3) { vm.onIntent(CounterIntent.Increment) }
        val count = vm.state.value.count!!
        assertEquals(3, count.done)
        assertTrue(count.isGoalReached)
        assertEquals(-1, count.remaining)
    }

    @Test
    fun decrementNeverGoesBelowZero() = runTest {
        repository.create("Gayatri", null)
        val vm = counterVm(1)
        vm.onIntent(CounterIntent.Decrement)
        assertEquals(0, vm.state.value.count!!.done)
    }

    @Test
    fun bigMinusWithoutGoalNeedsGoal() = runTest {
        repository.create("Gayatri", null)
        val vm = counterVm(1)
        vm.onIntent(
            CounterIntent.SaveSettings(
                CountSettings(goal = null, view = CounterViewMode.BIG_MINUS, sound = null, haptics = null),
            ),
        )
        assertTrue(vm.state.value.needsGoal)
    }

    @Test
    fun editAndResetFromCounter() = runTest {
        repository.create("Gayatri", null)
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
        repository.create("Gayatri", null)
        val vm = counterVm(1)
        repository.delete(1)
        assertTrue(vm.state.value.isMissing)
    }

    @Test
    fun storageFailureSurfacesError() = runTest {
        repository.failWrites = true
        val vm = listVm()
        vm.onIntent(CountListIntent.NewCount())
        assertEquals(UiError.Storage, vm.state.value.error)
    }
}
