package com.shivavashi.prana.feature.counter.more

import android.app.Application
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.UpdateCounterSettingsUseCase
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.ThemeMode
import com.shivavashi.prana.testing.FakeCountsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Settings page saves each change at once and leads to the pages with settings of their own. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class SettingsScreenTest {

    private val repository = FakeCountsRepository()
    private val opened = mutableListOf<MoreDestination>()

    private fun viewModel() =
        SettingsViewModel(ObserveCounterSettingsUseCase(repository), UpdateCounterSettingsUseCase(repository))

    private fun saved(): CounterSettings = runBlocking { repository.observeSettings().first() }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun changes_areSavedAtOnceAndKeepTheRest() = runComposeUiTest {
        val before = saved()
        setContent { SettingsScreen({}, hasWidget = true, opened::add, viewModel()) }
        onNodeWithTag(TestTags.SOUND_SWITCH).performScrollTo().assertIsOn().performClick()
        onNodeWithTag(TestTags.SOUND_SWITCH).assertIsOff()
        onNodeWithText("Night").performScrollTo().performClick()
        assertEquals(before.copy(sound = false, theme = ThemeMode.DARK), saved())
    }

    @Test
    fun aFailedSave_goesBackAndSaysSo() = runComposeUiTest {
        repository.failWrites = true
        setContent { SettingsScreen({}, hasWidget = true, opened::add, viewModel()) }
        onNodeWithTag(TestTags.HAPTICS_SWITCH).performScrollTo().performClick()
        onNodeWithTag(TestTags.HAPTICS_SWITCH).assertIsOn()
        onNodeWithText("Couldn't save", substring = true).assertExists()
    }

    @Test
    fun links_leadToTheOtherSettings() = runComposeUiTest {
        setContent { SettingsScreen({}, hasWidget = true, opened::add, viewModel()) }
        listOf(MoreTags.REMINDER, MoreTags.WIDGET, MoreTags.BACKUP).forEach {
            onNodeWithTag(it).performScrollTo().performClick()
        }
        assertEquals(listOf(MoreDestination.Reminder, MoreDestination.Widget, MoreDestination.Backup), opened)
    }

    @Test
    fun withoutAWidget_itsLinkIsLeftOut() = runComposeUiTest {
        setContent { SettingsScreen({}, hasWidget = false, opened::add, viewModel()) }
        onNodeWithTag(MoreTags.WIDGET).assertDoesNotExist()
    }
}
