package com.shivavashi.prana.feature.counter

import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.feature.counter.common.UiError
import com.shivavashi.prana.feature.counter.common.Undoable
import com.shivavashi.prana.feature.counter.list.CountListIntent
import com.shivavashi.prana.feature.counter.list.GroupIntent
import com.shivavashi.prana.feature.counter.list.GroupViewModel
import com.shivavashi.prana.feature.counter.list.ListDialog
import com.shivavashi.prana.model.GroupInput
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
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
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

/** One group's page: Navaratri, with Gayatri and Arunachala in it, and Hanuman outside. */
@OptIn(ExperimentalCoroutinesApi::class)
class GroupViewModelTest {

    private val repository = FakeCountsRepository()
    private val groups = FakeGroupsRepository(repository)
    private val settings = FakeSettingsRepository()
    private val currentDay = CurrentDay(FakeClock(LocalDate(2026, 11, 27))) { TimeZone.UTC }
    private val pages = CoroutineScope(Dispatchers.Unconfined)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        pages.cancel()
        Dispatchers.resetMain()
    }

    private suspend fun openPage(): GroupViewModel {
        listOf("Gayatri", "Arunachala", "Hanuman").forEach { repository.create(it, null) }
        groups.create(GroupInput("Navaratri", null, 100, LocalDate(2026, 12, 6), setOf(1, 2)))
        groups.create(GroupInput("Yearly", null, 1000, null, emptySet()))
        return CounterFeature(repository, groups, settings, currentDay).group(1).also { it.state.launchIn(pages) }
    }

    private val GroupViewModel.titles get() = state.value.progress?.counts?.map { it.title }

    @Test
    fun page_showsItsGroupWithTheCountsInTheListsOrder() = runTest {
        val vm = openPage()
        settings.update { it.copy(sort = SortOption(SortField.TITLE, descending = false)) }
        assertEquals(listOf("Arunachala", "Gayatri"), vm.titles)
        settings.update { it.copy(sort = SortOption(SortField.TITLE, descending = true)) }
        assertEquals(listOf("Gayatri", "Arunachala"), vm.titles)
        // To choose from in the dialogs.
        assertEquals(3, vm.state.value.counts.size)
        assertEquals(listOf("Navaratri", "Yearly"), vm.state.value.groups.map { it.group.name })
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun newCount_isDatedAndGetsTheGroupsPaceAsGoal() = runTest {
        val vm = openPage()
        vm.onIntent(GroupIntent.NewCount)
        vm.onIntent(GroupIntent.NewCount)
        val added = vm.state.value.progress?.counts.orEmpty().filter { it.id > 3 }
        // The phone's own date and time, which is already the next day where it is.
        assertEquals(setOf("2026-11-28T03:35", "2026-11-28T03:35_1"), added.map { it.title }.toSet())
        assertEquals(listOf<Int?>(10, 10), added.map { it.goal }) // 100 over the 10 days to Dec 6, counting today
    }

    @Test
    fun deletedCount_comesBackToItsGroupWithUndo() = runTest {
        val vm = openPage()
        val gayatri = repository.counts.first()
        vm.onIntent(CountListIntent.OpenDialog(ListDialog.ConfirmDelete(gayatri)))
        vm.onIntent(CountListIntent.Delete(gayatri))
        assertNull(vm.state.value.dialog)
        assertEquals(listOf("Arunachala"), vm.titles)
        assertEquals(Undoable.Deleted(gayatri), vm.state.value.undoable)

        vm.onIntent(CountListIntent.Undo)
        assertEquals(setOf("Gayatri", "Arunachala"), vm.titles?.toSet())
        assertNull(vm.state.value.undoable)
    }

    @Test
    fun deletedGroup_isGoneFromThePage() = runTest {
        val vm = openPage()
        vm.onIntent(CountListIntent.DeleteGroup(1, deleteCounts = false))
        assertNull(vm.state.value.progress)
        assertFalse(vm.state.value.isLoading)
        assertEquals(3, repository.counts.size)
    }

    @Test
    fun changesFromTheDialogs_areSavedAndCloseThem() = runTest {
        val vm = openPage()
        vm.onIntent(CountListIntent.OpenDialog(ListDialog.EditGroup(1)))
        assertEquals(ListDialog.EditGroup(1), vm.state.value.dialog)
        vm.onIntent(CountListIntent.SaveGroup(1, GroupInput("Navaratri 2", null, 50, null, setOf(3))))
        assertNull(vm.state.value.dialog)
        assertEquals("Navaratri 2", vm.state.value.progress?.group?.name)
        assertEquals(listOf("Hanuman"), vm.titles)
        vm.onIntent(CountListIntent.Rename(3, "Chalisa"))
        assertEquals(listOf("Chalisa"), vm.titles)
    }

    @Test
    fun failedSave_isReportedUntilDismissed() = runTest {
        val vm = openPage()
        repository.failWrites = true
        vm.onIntent(GroupIntent.NewCount)
        assertEquals(UiError.Storage, vm.state.value.error)
        vm.onIntent(CountListIntent.DismissError)
        assertNull(vm.state.value.error)
        assertTrue(vm.titles?.size == 2)
    }
}
