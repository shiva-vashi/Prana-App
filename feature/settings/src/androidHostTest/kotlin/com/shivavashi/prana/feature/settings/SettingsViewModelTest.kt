package com.shivavashi.prana.feature.settings

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.UpdateCounterSettingsUseCase
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.ThemeMode
import com.shivavashi.prana.testing.FakeCountsRepository
import com.shivavashi.prana.testing.Readers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** What the Settings page shows while several changes are on their way to the database. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val stored = FakeCountsRepository()

    /** Each value lets the next waiting save go on; false makes it fail. */
    private val saves = Channel<Boolean>()
    private val readers = Readers()
    private val slow = object : CountsRepository by stored {
        override fun observeSettings() = readers.count(stored.observeSettings())
        override suspend fun updateSettings(change: (CounterSettings) -> CounterSettings): Outcome<Unit> =
            if (saves.receive()) stored.updateSettings(change) else Outcome.Failure(AppError.Storage())
    }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun closedPage() =
        SettingsViewModel(ObserveCounterSettingsUseCase(slow), UpdateCounterSettingsUseCase(slow))

    /** With its page open for the whole test. */
    private fun TestScope.viewModel() = closedPage().also { it.state.launchIn(backgroundScope) }

    private fun SettingsViewModel.change(change: (CounterSettings) -> CounterSettings) =
        onIntent(SettingsIntent.Change(change))

    @Test
    fun quickChanges_areAllSavedAndNeverShowAnOldValue() = runTest(UnconfinedTestDispatcher()) {
        val vm = viewModel()
        val shown = mutableListOf<CounterSettings?>()
        vm.state.onEach { shown += it.settings }.launchIn(backgroundScope)

        vm.change { it.copy(sound = false) }
        vm.change { it.copy(theme = ThemeMode.DARK) }
        saves.send(true)
        saves.send(true)

        val both = CounterSettings(sound = false, theme = ThemeMode.DARK)
        assertEquals(both, stored.observeSettings().first())
        assertEquals(listOf(CounterSettings(), CounterSettings(sound = false), both), shown.distinct())
        assertEquals(2, shown.zipWithNext().count { (before, after) -> before != after }) // never back and forth
    }

    @Test
    fun aFailedSave_undoesOnlyItsOwnChange() = runTest(UnconfinedTestDispatcher()) {
        val vm = viewModel()
        vm.change { it.copy(sound = false) }
        vm.change { it.copy(theme = ThemeMode.DARK) }
        saves.send(false)
        saves.send(true)

        val expected = CounterSettings(theme = ThemeMode.DARK)
        assertEquals(expected, vm.state.value.settings)
        assertEquals(expected, stored.observeSettings().first())
        assertTrue(vm.state.value.saveFailed)
        vm.onIntent(SettingsIntent.MessageShown)
        assertFalse(vm.state.value.saveFailed)
    }

    @Test
    fun aClosedPage_readsNothingAndIsRightAgainWhenItOpens() = runTest(UnconfinedTestDispatcher()) {
        val vm = closedPage()
        assertEquals(0, readers.now)
        val page = vm.state.launchIn(backgroundScope)
        assertEquals(1, readers.now)
        page.cancel()
        advanceTimeBy(6.seconds)
        assertEquals(0, readers.now)

        stored.updateSettings { it.copy(haptics = false) }
        vm.state.launchIn(backgroundScope)
        assertEquals(CounterSettings(haptics = false), vm.state.value.settings)
    }

    @Test
    fun aChangeStillBeingSavedWhenThePageOpensAgain_isShownAndItsFailureReported() =
        runTest(UnconfinedTestDispatcher()) {
            val vm = closedPage()
            val page = vm.state.launchIn(backgroundScope)
            vm.change { it.copy(sound = false) }
            page.cancel()
            advanceTimeBy(6.seconds)

            vm.state.launchIn(backgroundScope)
            assertEquals(CounterSettings(sound = false), vm.state.value.settings)
            saves.send(false)
            assertEquals(CounterSettings(), vm.state.value.settings)
            assertTrue(vm.state.value.saveFailed)
        }

    @Test
    fun aSaveThatFailsAtOnce_isUndoneToo() = runTest(UnconfinedTestDispatcher()) {
        stored.failWrites = true
        val vm = SettingsViewModel(ObserveCounterSettingsUseCase(stored), UpdateCounterSettingsUseCase(stored))
        vm.state.launchIn(backgroundScope)
        vm.change { it.copy(sound = false) }
        assertEquals(CounterSettings(), vm.state.value.settings)
        assertTrue(vm.state.value.saveFailed)
    }

    @Test
    fun afterASave_changesMadeElsewhereShowAgain() = runTest(UnconfinedTestDispatcher()) {
        val vm = viewModel()
        vm.change { it.copy(sound = false) }
        saves.send(true)
        stored.updateSettings { it.copy(haptics = false) }
        assertEquals(CounterSettings(sound = false, haptics = false), vm.state.value.settings)
    }
}
