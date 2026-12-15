package com.shivavashi.prana.feature.widget

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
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

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetSettingsViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    /** A view model whose state is collected for the length of the test. */
    private fun viewModel(scope: CoroutineScope, controller: FakeGitaWidgetController = FakeGitaWidgetController()) =
        WidgetSettingsViewModel(controller).also { it.state.launchIn(scope) }

    @Test
    fun init_loadsTheVerseShowingNow() = runTest(UnconfinedTestDispatcher()) {
        val vm = viewModel(backgroundScope)
        val state = vm.state.value
        assertFalse(state.isLoadingVerse)
        assertEquals("2.47", state.verse?.reference)
        assertTrue(state.canAddToHomeScreen)
    }

    @Test
    fun nextVerse_movesOnAndShowsIt() = runTest(UnconfinedTestDispatcher()) {
        val vm = viewModel(backgroundScope)
        vm.onIntent(WidgetSettingsIntent.NextVerse)
        assertEquals("18.66", vm.state.value.verse?.reference)
    }

    @Test
    fun settingIntents_saveThroughTheController() = runTest(UnconfinedTestDispatcher()) {
        val controller = FakeGitaWidgetController()
        val vm = viewModel(backgroundScope, controller)
        vm.onIntent(WidgetSettingsIntent.SetTheme(WidgetTheme.DARK))
        vm.onIntent(WidgetSettingsIntent.SetInterval(RefreshInterval.DAILY))
        vm.onIntent(WidgetSettingsIntent.SetShown(DisplayField.EXPLANATION, true))
        val expected = GitaWidgetSettings(
            theme = WidgetTheme.DARK,
            showExplanation = true,
            interval = RefreshInterval.DAILY,
        )
        assertEquals(expected, controller.settings.value)
        assertEquals(expected, vm.state.value.settings)
    }

    @Test
    fun setShown_keepsTheLastTextBlockOn() = runTest(UnconfinedTestDispatcher()) {
        val controller = FakeGitaWidgetController()
        val vm = viewModel(backgroundScope, controller)
        vm.onIntent(WidgetSettingsIntent.SetShown(DisplayField.TRANSLATION, false))
        assertTrue(controller.settings.value.showTranslation)
    }

    @Test
    fun addToHomeScreen_refusedByLauncher_flagsAndDismisses() = runTest(UnconfinedTestDispatcher()) {
        val controller = FakeGitaWidgetController(addAccepted = false)
        val vm = viewModel(backgroundScope, controller)
        vm.onIntent(WidgetSettingsIntent.AddToHomeScreen)
        assertEquals(1, controller.addRequests)
        assertTrue(vm.state.value.addFailed)
        vm.onIntent(WidgetSettingsIntent.DismissMessage)
        assertFalse(vm.state.value.addFailed)
    }

    @Test
    fun addToHomeScreen_accepted_doesNotFlag() = runTest(UnconfinedTestDispatcher()) {
        val controller = FakeGitaWidgetController()
        val vm = viewModel(backgroundScope, controller)
        vm.onIntent(WidgetSettingsIntent.AddToHomeScreen)
        assertFalse(vm.state.value.addFailed)
    }

    @Test
    fun addToHomeScreen_alreadyPlaced_doesNotAskAgain() = runTest(UnconfinedTestDispatcher()) {
        val controller = FakeGitaWidgetController(onHomeScreen = true)
        val vm = viewModel(backgroundScope, controller)
        vm.onIntent(WidgetSettingsIntent.AddToHomeScreen)
        assertEquals(0, controller.addRequests)
        assertTrue(vm.state.value.alreadyAdded)
        assertFalse(vm.state.value.addFailed)
        vm.onIntent(WidgetSettingsIntent.DismissMessage)
        assertFalse(vm.state.value.alreadyAdded)
    }

    @Test
    fun addToHomeScreen_tappedTwice_asksOnlyOnce() = runTest(UnconfinedTestDispatcher()) {
        val controller = FakeGitaWidgetController()
        val vm = viewModel(backgroundScope, controller)
        vm.onIntent(WidgetSettingsIntent.AddToHomeScreen)
        vm.onIntent(WidgetSettingsIntent.AddToHomeScreen)
        assertEquals(1, controller.addRequests)
        assertTrue(vm.state.value.alreadyAdded)
    }
}
