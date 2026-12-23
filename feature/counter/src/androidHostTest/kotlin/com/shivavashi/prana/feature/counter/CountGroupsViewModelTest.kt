package com.shivavashi.prana.feature.counter

import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.feature.counter.common.UiError
import com.shivavashi.prana.feature.counter.detail.CountGroupsIntent
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.testing.FakeClock
import com.shivavashi.prana.testing.FakeCountsRepository
import com.shivavashi.prana.testing.FakeGroupsRepository
import com.shivavashi.prana.testing.FakeSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
import kotlin.test.assertNull

/** Changing the groups of one count from its counter. */
@OptIn(ExperimentalCoroutinesApi::class)
class CountGroupsViewModelTest {

    private val counts = FakeCountsRepository()
    private val groups = FakeGroupsRepository(counts)
    private val currentDay = CurrentDay(FakeClock(LocalDate(2026, 12, 23))) { TimeZone.UTC }
    private val vm by lazy { CounterFeature(counts, groups, FakeSettingsRepository(), currentDay).countGroups(1) }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun members() = groups.observeMembers().first().map { it.groupId to it.countId }.toSet()

    @Test
    fun savedGroups_replaceThoseOfThisCountOnly() = runTest {
        repeat(2) { counts.create("Count $it", null) }
        groups.create(GroupInput("A", null, 100, null, setOf(1, 2)))
        groups.create(GroupInput("B", null, 100, null, emptySet()))
        vm.onIntent(CountGroupsIntent.SaveGroups(setOf(2)))
        assertEquals(setOf(2L to 1L, 1L to 2L), members())
        assertNull(vm.state.value.error)
    }

    @Test
    fun aNewGroup_holdsThisCountEvenIfItWasNotTicked() = runTest {
        repeat(2) { counts.create("Count $it", null) }
        vm.onIntent(CountGroupsIntent.CreateGroup(GroupInput(" Yearly ", null, 100, null, setOf(2))))
        assertEquals("Yearly", groups.groups.single().name)
        assertEquals(setOf(1L to 1L, 1L to 2L), members())
    }

    @Test
    fun aFailedSave_isToldUntilItIsDismissed() = runTest {
        groups.failWrites = true
        listOf(
            CountGroupsIntent.SaveGroups(setOf(1)),
            CountGroupsIntent.CreateGroup(GroupInput("Yearly", null, 100, null, emptySet())),
        ).forEach {
            vm.onIntent(it)
            assertEquals(UiError.Storage, vm.state.value.error, "$it")
            vm.onIntent(CountGroupsIntent.DismissError)
            assertNull(vm.state.value.error)
        }
    }
}
