package com.shivavashi.prana.feature.settings

import android.app.Application
import android.provider.Settings
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.designsystem.SwitchRow
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.UpdateCounterSettingsUseCase
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.ThemeMode
import com.shivavashi.prana.testing.FakeSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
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

    private val repository = FakeSettingsRepository()
    private val opened = mutableListOf<MoreDestination>()

    /** Stands in for the settings that the app passes in. */
    private val fields: SettingsFields = { settings, onChange ->
        SwitchRow("Click sound", settings.sound, SOUND) { on -> onChange { it.copy(sound = on) } }
        SwitchRow("Haptics", settings.haptics, HAPTICS) { on -> onChange { it.copy(haptics = on) } }
        TextButton(onClick = { onChange { it.copy(theme = ThemeMode.DARK) } }) { Text("Night") }
    }

    private fun viewModel() =
        SettingsViewModel(ObserveCounterSettingsUseCase(repository), UpdateCounterSettingsUseCase(repository))

    private fun saved(): CounterSettings = runBlocking { repository.observe().first() }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun changes_areSavedAtOnceAndKeepTheRest() = runComposeUiTest {
        val before = saved()
        setContent { SettingsScreen({}, opened::add, fields, viewModel()) }
        onNodeWithTag(SOUND).performScrollTo().assertIsOn().performClick()
        onNodeWithTag(SOUND).assertIsOff()
        onNodeWithText("Night").performScrollTo().performClick()
        assertEquals(before.copy(sound = false, theme = ThemeMode.DARK), saved())
    }

    @Test
    fun shortcuts_canBeTurnedOff() = runComposeUiTest {
        setContent { SettingsScreen({}, opened::add, fields, viewModel()) }
        onNodeWithTag(MoreTags.SHORTCUTS_SWITCH).performScrollTo().assertIsOn().performClick()
        onNodeWithTag(MoreTags.SHORTCUTS_SWITCH).assertIsOff()
        assertEquals(CounterSettings(showShortcuts = false), saved())
    }

    @Test
    fun aFailedSave_goesBackAndSaysSo() = runComposeUiTest {
        repository.failWrites = true
        setContent { SettingsScreen({}, opened::add, fields, viewModel()) }
        onNodeWithTag(HAPTICS).performScrollTo().performClick()
        onNodeWithTag(HAPTICS).assertIsOn()
        onNodeWithText("Couldn't save", substring = true).assertExists()
    }

    @Test
    fun links_leadToTheOtherSettings() = runComposeUiTest {
        setContent { SettingsScreen({}, opened::add, fields, viewModel()) }
        listOf(MoreTags.REMINDER, MoreTags.BACKUP).forEach {
            onNodeWithTag(it).performScrollTo().performClick()
        }
        assertEquals(listOf(MoreDestination.Reminder, MoreDestination.Backup), opened)
    }

    @Test
    fun language_opensThePhonesPageForIt() = runComposeUiTest {
        setContent { SettingsScreen({}, opened::add, fields, viewModel()) }
        onNodeWithTag(MoreTags.LANGUAGE).performScrollTo().performClick()
        val intent = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertEquals(Settings.ACTION_APP_LOCALE_SETTINGS, intent.action)
    }

    private companion object {
        const val SOUND = "sound"
        const val HAPTICS = "haptics"
    }
}
