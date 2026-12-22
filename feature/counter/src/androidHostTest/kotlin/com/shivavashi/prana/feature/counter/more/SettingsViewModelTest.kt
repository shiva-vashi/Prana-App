package com.shivavashi.prana.feature.counter.more

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.UpdateCounterSettingsUseCase
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.ThemeMode
import com.shivavashi.prana.testing.FakeCountsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What the Settings page shows while several changes are on their way to the database. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val stored = FakeCountsRepository()

    /** Each value lets the next waiting save go on; false makes it fail. */
    private val saves = Channel<Boolean>()
    private val slow = object : CountsRepository by stored {
        override suspend fun updateSettings(change: (CounterSettings) -> CounterSettings): Outcome<Unit> =
            if (saves.receive()) stored.updateSettings(change) else Outcome.Failure(AppError.Storage())
    }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = SettingsViewModel(ObserveCounterSettingsUseCase(slow), UpdateCounterSettingsUseCase(slow))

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
    fun afterASave_changesMadeElsewhereShowAgain() = runTest(UnconfinedTestDispatcher()) {
        val vm = viewModel()
        vm.change { it.copy(sound = false) }
        saves.send(true)
        stored.updateSettings { it.copy(haptics = false) }
        assertEquals(CounterSettings(sound = false, haptics = false), vm.state.value.settings)
    }
}
