package com.shivavashi.prana.feature.counter.reminder

import android.Manifest
import android.app.Application
import android.content.Intent
import android.provider.Settings
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.domain.usecase.ObserveReminderUseCase
import com.shivavashi.prana.domain.usecase.SaveReminderUseCase
import com.shivavashi.prana.model.Reminder
import com.shivavashi.prana.testing.FakeReminderRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalTime
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The reminder's ViewModel and page, including the notification permission. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "h900dp")
class ReminderTest {

    private class FakeController(var allowed: Boolean) : ReminderController {
        /** The time now scheduled; null when nothing is. */
        var scheduled: LocalTime? = null
        override suspend fun isAllowed() = allowed
        override suspend fun schedule(time: LocalTime) {
            scheduled = time
        }

        override suspend fun cancel() {
            scheduled = null
        }
    }

    private val repository = FakeReminderRepository()
    private val controller = FakeController(allowed = true)
    private val sixAm = LocalTime(6, 0)

    private fun viewModel() =
        ReminderViewModel(ObserveReminderUseCase(repository), SaveReminderUseCase(repository), controller)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    // --- ViewModel ---

    @Test
    fun turningOnWhenAllowed_savesAndSchedulesWithoutAsking() {
        val vm = viewModel()
        assertEquals(ReminderState(reminder = Reminder(isOn = false, time = sixAm)), vm.state.value)

        vm.onIntent(ReminderIntent.SetOn(true))

        assertEquals(ReminderState(reminder = Reminder(isOn = true, time = sixAm)), vm.state.value)
        assertEquals(sixAm, controller.scheduled)
    }

    @Test
    fun permissionGranted_turnsItOn() {
        controller.allowed = false
        val vm = viewModel()

        vm.onIntent(ReminderIntent.SetOn(true))
        assertTrue(vm.state.value.asksPermission)
        assertFalse(repository.saved.value.isOn)

        vm.onIntent(ReminderIntent.PermissionAsked)
        assertFalse(vm.state.value.asksPermission)
        controller.allowed = true
        vm.onIntent(ReminderIntent.PermissionAnswered)

        assertEquals(ReminderState(reminder = Reminder(isOn = true, time = sixAm)), vm.state.value)
        assertEquals(sixAm, controller.scheduled)
    }

    @Test
    fun permissionDenied_staysOffUntilAllowedInSettings() {
        controller.allowed = false
        val vm = viewModel()
        vm.onIntent(ReminderIntent.SetOn(true))
        vm.onIntent(ReminderIntent.PermissionAsked)
        vm.onIntent(ReminderIntent.PermissionAnswered)

        assertTrue(vm.state.value.wasRefused)
        assertFalse(repository.saved.value.isOn)
        assertNull(controller.scheduled)

        controller.allowed = true
        vm.onIntent(ReminderIntent.Resumed)
        assertEquals(ReminderState(reminder = Reminder(isOn = false, time = sixAm)), vm.state.value)
    }

    @Test
    fun permissionRemovedLater_isNoticedAndTheReminderStaysOn() {
        repository.saved.value = Reminder(isOn = true)
        val vm = viewModel()
        controller.allowed = false
        vm.onIntent(ReminderIntent.Resumed)
        assertFalse(vm.state.value.isAllowed)
        assertTrue(repository.saved.value.isOn)
    }

    @Test
    fun changingTheTime_reschedulesOnlyWhenOn() {
        val vm = viewModel()
        vm.onIntent(ReminderIntent.SetTime(LocalTime(19, 30)))
        assertEquals(Reminder(isOn = false, time = LocalTime(19, 30)), repository.saved.value)
        assertNull(controller.scheduled)

        vm.onIntent(ReminderIntent.SetOn(true))
        vm.onIntent(ReminderIntent.SetTime(LocalTime(20, 0)))
        assertEquals(LocalTime(20, 0), controller.scheduled)

        vm.onIntent(ReminderIntent.SetOn(false))
        assertNull(controller.scheduled)
        assertEquals(Reminder(isOn = false, time = LocalTime(20, 0)), repository.saved.value)
    }

    @Test
    fun aFailedSave_schedulesNothingAndSaysSo() {
        repository.failWrites = true
        val vm = viewModel()
        vm.onIntent(ReminderIntent.SetOn(true))
        assertTrue(vm.state.value.saveFailed)
        assertNull(controller.scheduled)
        vm.onIntent(ReminderIntent.MessageShown)
        assertFalse(vm.state.value.saveFailed)
    }

    // --- Page ---

    private fun use24Hour(on: Boolean) = Settings.System.putString(
        RuntimeEnvironment.getApplication().contentResolver,
        Settings.System.TIME_12_24,
        if (on) "24" else "12",
    )

    @Test
    fun page_showsTheTimeInThePhonesStyle() {
        listOf(true to "18:05", false to "6:05 PM").forEach { (is24Hour, text) ->
            use24Hour(is24Hour)
            runComposeUiTest {
                setContent { ReminderContent(ReminderState(Reminder(time = LocalTime(18, 5))), {}, {}, {}) }
                onNodeWithText(text).assertExists()
            }
        }
    }

    @Test
    fun page_turnsOnAndPicksATime() = runComposeUiTest {
        use24Hour(false)
        setContent { ReminderScreen(onBack = {}, viewModel = viewModel()) }
        onNodeWithTag(ReminderTags.SWITCH).assertIsOff().performClick()
        onNodeWithTag(ReminderTags.SWITCH).assertIsOn()
        onNodeWithTag(ReminderTags.WARNING).assertDoesNotExist()

        onNodeWithTag(ReminderTags.TIME).performClick()
        onNodeWithText("PM").performClick()
        onNodeWithTag(ReminderTags.TIME_OK).performClick()

        onNodeWithText("6:00 PM").assertExists()
        assertEquals(LocalTime(18, 0), controller.scheduled)
    }

    @Test
    fun page_cancellingThePickerChangesNothing() = runComposeUiTest {
        setContent { ReminderScreen(onBack = {}, viewModel = viewModel()) }
        onNodeWithTag(ReminderTags.TIME).performClick()
        onNodeWithText("Cancel").performClick()
        onNodeWithTag(ReminderTags.TIME_OK).assertDoesNotExist()
        assertEquals(Reminder(), repository.saved.value)
    }

    @Test
    fun page_refusedAndRemovedPermissionEachExplainHowToAllowIt() {
        val refused = ReminderState(Reminder(isOn = false), isAllowed = false, wasRefused = true)
        val removed = ReminderState(Reminder(isOn = true), isAllowed = false)
        listOf(refused to "The reminder is off", removed to "The reminder is on").forEach { (state, text) ->
            var opened = 0
            runComposeUiTest {
                setContent { ReminderContent(state, {}, onOpenSettings = { opened++ }, onIntent = {}) }
                onNodeWithText(text, substring = true).assertExists()
                onNodeWithTag(ReminderTags.OPEN_SETTINGS).performClick()
            }
            assertEquals(1, opened)
        }
    }

    @Test
    fun page_notAllowedButNeverAsked_showsNoWarning() = runComposeUiTest {
        setContent { ReminderContent(ReminderState(Reminder(), isAllowed = false), {}, {}, {}) }
        onNodeWithTag(ReminderTags.WARNING).assertDoesNotExist()
    }

    @Test
    fun page_failedSaveShowsAMessage() = runComposeUiTest {
        repository.failWrites = true
        setContent { ReminderScreen(onBack = {}, viewModel = viewModel()) }
        onNodeWithTag(ReminderTags.SWITCH).performClick()
        onNodeWithTag(ReminderTags.SWITCH).assertIsOff()
        onNodeWithText("Couldn't save", substring = true).assertExists()
    }

    // --- Android permission ---

    @Test
    fun permission_asksAndroid13ForNotifications() = runComposeUiTest {
        controller.allowed = false
        setContent { ReminderScreen(onBack = {}, viewModel = viewModel()) }
        onNodeWithTag(ReminderTags.SWITCH).performClick()
        waitForIdle()
        val asked = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertTrue(
            Manifest.permission.POST_NOTIFICATIONS in
                asked.getStringArrayExtra("android.content.pm.extra.REQUEST_PERMISSIONS_NAMES").orEmpty(),
        )
    }

    @Test
    @Config(sdk = [32])
    fun permission_beforeAndroid13_answersAtOnce() = runComposeUiTest {
        controller.allowed = false
        setContent { ReminderScreen(onBack = {}, viewModel = viewModel()) }
        onNodeWithTag(ReminderTags.SWITCH).performClick()
        onNodeWithTag(ReminderTags.OPEN_SETTINGS).performClick()
        val intent: Intent = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, intent.action)
    }
}
