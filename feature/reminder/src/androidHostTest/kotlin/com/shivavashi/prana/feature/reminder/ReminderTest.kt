package com.shivavashi.prana.feature.reminder

import android.Manifest
import android.app.Application
import android.content.Intent
import android.provider.Settings
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.domain.repository.ReminderRepository
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.domain.usecase.DeleteReminderUseCase
import com.shivavashi.prana.domain.usecase.ObserveRemindersUseCase
import com.shivavashi.prana.domain.usecase.ObserveVowsUseCase
import com.shivavashi.prana.domain.usecase.ReminderItem
import com.shivavashi.prana.domain.usecase.SaveReminderUseCase
import com.shivavashi.prana.model.MAX_REMINDERS
import com.shivavashi.prana.model.Reminder
import com.shivavashi.prana.model.ReminderRepeat
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.testing.FakeClock
import com.shivavashi.prana.testing.FakeReminderRepository
import com.shivavashi.prana.testing.FakeVowsRepository
import com.shivavashi.prana.testing.Readers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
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
import kotlin.time.Duration.Companion.seconds

/** The reminders' ViewModel and page, including the notification permission. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "h900dp")
class ReminderTest {

    private class FakeController(var allowed: Boolean) : ReminderController {
        override val skipsKeptDays = true
        override val limitsRepeats = false
        var exact = true
        var settingsOpened = 0
        override suspend fun isAllowed() = allowed
        override fun isExact() = exact
        override fun openExactSettings() {
            settingsOpened++
        }
    }

    private val start = LocalDate(2026, 12, 1)
    private val repository = FakeReminderRepository()
    private val vows = FakeVowsRepository()
    private val controller = FakeController(allowed = true)
    private val sixAm = LocalTime(6, 0)
    private val six = Reminder(id = 1, isOn = true, time = sixAm)
    private val vow = Vow(0, "Morning", "", listOf("Lamp"), lengthDays = 40, startDay = start, false)

    /** Every page is open for the whole test. */
    private val pages = CoroutineScope(Dispatchers.Unconfined)

    private fun viewModel(repository: ReminderRepository = this.repository) =
        closedPage(repository).also { it.state.launchIn(pages) }

    private fun closedPage(repository: ReminderRepository): ReminderViewModel {
        val observeVows = ObserveVowsUseCase(vows)
        return ReminderViewModel(
            ObserveRemindersUseCase(repository, observeVows, CurrentDay(FakeClock(start)) { TimeZone.UTC }) { start },
            observeVows,
            SaveReminderUseCase(repository),
            DeleteReminderUseCase(repository),
            controller,
        )
    }

    private fun item(reminder: Reminder) = ReminderItem(reminder, vow = null, progress = null)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        pages.cancel()
        Dispatchers.resetMain()
    }

    // --- ViewModel ---

    @Test
    fun addingWhenAllowed_savesWithoutAsking() {
        val vm = viewModel()
        assertEquals(emptyList(), vm.state.value.reminders)

        vm.onIntent(ReminderIntent.Add(sixAm))
        vm.onIntent(ReminderIntent.Add(LocalTime(19, 30)))

        assertEquals(listOf(six, Reminder(id = 2, time = LocalTime(19, 30))), repository.saved.value)
        assertFalse(vm.state.value.asksPermission)
    }

    @Test
    fun permissionGranted_addsIt() {
        controller.allowed = false
        val vm = viewModel()

        vm.onIntent(ReminderIntent.Add(sixAm))
        assertTrue(vm.state.value.asksPermission)
        assertTrue(repository.saved.value.isEmpty())

        vm.onIntent(ReminderIntent.PermissionAsked)
        assertFalse(vm.state.value.asksPermission)
        controller.allowed = true
        vm.onIntent(ReminderIntent.PermissionAnswered)
        vm.onIntent(ReminderIntent.PermissionAnswered)

        assertEquals(listOf(six), repository.saved.value)
    }

    @Test
    fun permissionDenied_keepsItOffUntilAllowedInSettings() {
        controller.allowed = false
        val vm = viewModel()
        vm.onIntent(ReminderIntent.Add(sixAm))
        vm.onIntent(ReminderIntent.PermissionAsked)
        vm.onIntent(ReminderIntent.PermissionAnswered)

        assertTrue(vm.state.value.wasRefused)
        assertEquals(listOf(six.copy(isOn = false)), repository.saved.value)

        controller.allowed = true
        vm.onIntent(ReminderIntent.Resumed)
        assertFalse(vm.state.value.wasRefused)
        vm.onIntent(ReminderIntent.SetOn(six, true))
        assertEquals(listOf(six), repository.saved.value)
    }

    @Test
    fun permissionRemovedLater_isNoticedAndTheReminderStaysOn() {
        repository.saved.value = listOf(six)
        val vm = viewModel()
        controller.allowed = false
        vm.onIntent(ReminderIntent.Resumed)
        assertFalse(vm.state.value.isAllowed)
        assertTrue(vm.state.value.isAnyOn)
    }

    @Test
    fun changes_areSavedAndOnlyTheSwitchTurnsItOnOrOff() {
        repository.saved.value = listOf(six.copy(isOn = false))
        val vm = viewModel()
        vm.onIntent(ReminderIntent.SetTime(1, LocalTime(19, 30)))
        assertEquals(LocalTime(19, 30), repository.saved.value.single().time)
        assertFalse(repository.saved.value.single().isOn)

        vm.onIntent(ReminderIntent.SetOn(repository.saved.value.single(), true))
        vm.onIntent(ReminderIntent.ToggleDay(1, DayOfWeek.MONDAY))
        assertEquals(DayOfWeek.entries.toSet() - DayOfWeek.MONDAY, repository.saved.value.single().days)
        vm.onIntent(ReminderIntent.ToggleDay(1, DayOfWeek.MONDAY))
        assertEquals(DayOfWeek.entries.toSet(), repository.saved.value.single().days)
        assertTrue(repository.saved.value.single().isOn)

        vm.onIntent(ReminderIntent.SetOn(six, false))
        assertFalse(repository.saved.value.single().isOn)
    }

    @Test
    fun theLastDay_cannotBeRemoved() {
        repository.saved.value = listOf(six.copy(days = setOf(DayOfWeek.FRIDAY)))
        viewModel().onIntent(ReminderIntent.ToggleDay(1, DayOfWeek.FRIDAY))
        assertEquals(setOf(DayOfWeek.FRIDAY), repository.saved.value.single().days)
    }

    @Test
    fun aSankalpa_canBeChosenAndIsNoticedWhenItEnds() = runTest {
        vows.create(vow)
        repository.saved.value = listOf(six)
        val vm = viewModel()
        assertEquals("Morning", vm.state.value.vows.single().name)
        vm.onIntent(ReminderIntent.SetVow(1, 1))
        assertEquals(1L, repository.saved.value.single().vowId)
        assertFalse(vm.state.value.reminders.orEmpty().single().isOver)

        vows.close(vow.copy(id = 1, status = VowStatus.ENDED))
        assertTrue(vm.state.value.vows.isEmpty())
        assertTrue(vm.state.value.reminders.orEmpty().single().isOver)
        assertFalse(vm.state.value.isAnyOn)
    }

    @Test
    fun deleting_removesIt() {
        val vm = viewModel()
        vm.onIntent(ReminderIntent.Add(sixAm))
        vm.onIntent(ReminderIntent.Delete(1))
        assertTrue(repository.saved.value.isEmpty())
    }

    @Test
    fun noMoreThanTheLimitCanBeAdded() {
        val vm = viewModel()
        repeat(MAX_REMINDERS + 1) { vm.onIntent(ReminderIntent.Add(sixAm)) }
        assertEquals(MAX_REMINDERS, repository.saved.value.size)
        assertFalse(vm.state.value.canAdd)
    }

    @Test
    fun aFailedSaveOrDelete_changesNothingAndSaysSo() {
        val vm = viewModel()
        vm.onIntent(ReminderIntent.Add(sixAm))
        repository.failWrites = true
        listOf(ReminderIntent.Add(sixAm), ReminderIntent.Delete(1)).forEach {
            vm.onIntent(it)
            assertTrue(vm.state.value.saveFailed)
            assertEquals(listOf(six), repository.saved.value)
            vm.onIntent(ReminderIntent.MessageShown)
            assertFalse(vm.state.value.saveFailed)
        }
    }

    @Test
    fun aChangeThatTakesTooLong_isReportedAndDoesNotHoldUpTheNext() = runTest {
        repository.saved.value = listOf(six)
        var isReadable = true
        val vm = viewModel(
            object : ReminderRepository by repository {
                override fun observe() = if (isReadable) repository.observe() else flow { awaitCancellation() }
            },
        )
        isReadable = false
        vm.onIntent(ReminderIntent.SetOn(six, false))
        advanceTimeBy(6.seconds)
        assertTrue(vm.state.value.saveFailed)

        isReadable = true
        vm.onIntent(ReminderIntent.SetOn(six, false))
        assertFalse(repository.saved.value.single().isOn)
    }

    @Test
    fun aClosedPage_readsNothingButStillSaves() = runTest {
        repository.saved.value = listOf(six)
        val readers = Readers()
        val vm = closedPage(
            object : ReminderRepository by repository {
                override fun observe() = readers.count(repository.observe())
            },
        )
        assertEquals(0, readers.now)
        val page = vm.state.launchIn(backgroundScope)
        runCurrent()
        assertEquals(1, readers.now)
        page.cancel()
        advanceTimeBy(6.seconds)
        assertEquals(0, readers.now)

        vm.onIntent(ReminderIntent.SetOn(six, false))
        assertFalse(repository.saved.value.single().isOn)
        vm.state.launchIn(backgroundScope)
        runCurrent()
        assertFalse(vm.state.value.isAnyOn)
    }

    // --- Page ---

    private fun use24Hour(on: Boolean) = Settings.System.putString(
        RuntimeEnvironment.getApplication().contentResolver,
        Settings.System.TIME_12_24,
        if (on) "24" else "12",
    )

    private fun showing(vararg reminders: Reminder) = ReminderState(reminders.map(::item))

    @Test
    fun page_showsTheTimeInThePhonesStyle() {
        listOf(true to "18:05", false to "6:05 PM").forEach { (is24Hour, text) ->
            use24Hour(is24Hour)
            runComposeUiTest {
                setContent { ReminderContent(showing(six.copy(time = LocalTime(18, 5))), {}, {}, {}) }
                onNodeWithText(text).assertExists()
                onNodeWithContentDescription("Reminder at $text").assertIsOn()
            }
        }
    }

    @Test
    fun page_addsChangesAndRemoves() = runComposeUiTest {
        use24Hour(false)
        setContent { ReminderScreen(onBack = {}, viewModel = viewModel()) }
        onNodeWithTag(ReminderTags.ADD).performClick()
        onNodeWithTag(ReminderTags.TIME_OK).performClick()
        onNodeWithTag(ReminderTags.SWITCH_PREFIX + 1).assertIsOn()
        onNodeWithTag(ReminderTags.WARNING).assertDoesNotExist()

        onNodeWithTag(ReminderTags.TIME_PREFIX + 1).performClick()
        onNodeWithText("PM").performClick()
        onNodeWithTag(ReminderTags.TIME_OK).performClick()
        onNodeWithText("6:00 PM").assertExists()
        onNodeWithContentDescription("Sunday").assertIsOn().performClick()
        onNodeWithContentDescription("Sunday").assertIsOff()
        // Without a sankalpa there is nothing to choose from.
        onNodeWithTag(ReminderTags.PURPOSE_PREFIX + 1).assertDoesNotExist()
        assertEquals(
            Reminder(1, isOn = true, LocalTime(18, 0), DayOfWeek.entries.toSet() - DayOfWeek.SUNDAY),
            repository.saved.value.single(),
        )

        onNodeWithTag(ReminderTags.SWITCH_PREFIX + 1).performClick()
        onNodeWithTag(ReminderTags.SWITCH_PREFIX + 1).assertIsOff()
        onNodeWithTag(ReminderTags.REMOVE_PREFIX + 1).performClick()
        onNodeWithTag(ReminderTags.SWITCH_PREFIX + 1).assertDoesNotExist()
    }

    private fun savedRepeat() = repository.saved.value.single().repeat

    @Test
    fun page_repeatsEverySoManyMinutesOrHours() = runComposeUiTest {
        use24Hour(false)
        repository.saved.value = listOf(six)
        setContent { ReminderScreen(onBack = {}, viewModel = viewModel()) }
        onNodeWithTag(ReminderTags.REPEAT_PREFIX + 1).performScrollTo().assertIsOff().performClick()
        assertEquals(ReminderRepeat(60, LocalTime(21, 0)), savedRepeat())
        onNodeWithText("Times a day: 16, only from 6:00 AM to 9:00 PM").assertExists()

        onNodeWithTag(ReminderTags.EVERY_PREFIX + 1).performTextReplacement("४५")
        onNodeWithTag(ReminderTags.EVERY_PREFIX + 1).assertTextContains("45")
        // 45 hours is too long, so nothing changes until the unit does.
        onNodeWithText("Choose from 10 minutes to 12 hours.").assertExists()
        assertEquals(60, savedRepeat()?.everyMinutes)
        onNodeWithText("min").performClick()
        assertEquals(45, savedRepeat()?.everyMinutes)
        onNodeWithText("Times a day: 21, only from 6:00 AM to 9:00 PM").assertExists()

        onNodeWithTag(ReminderTags.UNTIL_PREFIX + 1).performScrollTo().performClick()
        onNodeWithText("AM").performClick()
        onNodeWithTag(ReminderTags.TIME_OK).performClick()
        assertEquals(LocalTime(9, 0), savedRepeat()?.until)

        onNodeWithTag(ReminderTags.REPEAT_PREFIX + 1).performScrollTo().performClick()
        assertNull(savedRepeat())
    }

    @Test
    fun page_neverRepeatsPastMidnight() = runComposeUiTest {
        use24Hour(false)
        repository.saved.value = listOf(six.copy(time = LocalTime(22, 30)))
        setContent { ReminderScreen(onBack = {}, viewModel = viewModel()) }
        onNodeWithTag(ReminderTags.REPEAT_PREFIX + 1).performScrollTo().performClick()
        assertEquals(LocalTime(23, 59), savedRepeat()?.until)

        onNodeWithTag(ReminderTags.UNTIL_PREFIX + 1).performScrollTo().performClick()
        onNodeWithText("AM").performClick()
        onNodeWithTag(ReminderTags.TIME_OK).performClick()
        onNodeWithText("Choose a time after 10:30 PM.").assertExists()
        assertEquals(LocalTime(23, 59), savedRepeat()?.until)
    }

    @Test
    fun page_anotherFirstTime_removesTheMessageAboutTheLastOne() = runComposeUiTest {
        use24Hour(false)
        repository.saved.value = listOf(six.copy(time = LocalTime(22, 30)))
        val vm = viewModel()
        setContent { ReminderScreen(onBack = {}, viewModel = vm) }
        onNodeWithTag(ReminderTags.REPEAT_PREFIX + 1).performScrollTo().performClick()
        onNodeWithTag(ReminderTags.UNTIL_PREFIX + 1).performScrollTo().performClick()
        onNodeWithText("AM").performClick()
        onNodeWithTag(ReminderTags.TIME_OK).performClick()
        onNodeWithText("Choose a time after", substring = true).assertExists()

        vm.onIntent(ReminderIntent.SetTime(1, sixAm))
        onNodeWithText("Choose a time after", substring = true).assertDoesNotExist()
    }

    @Test
    fun page_saysWhenThePhoneLimitsRepeats() = runComposeUiTest {
        val state = showing(six.copy(repeat = ReminderRepeat(90, LocalTime(21, 0)))).copy(limitsRepeats = true)
        setContent { ReminderContent(state, {}, {}, {}) }
        onNodeWithText("Open Prana now and then", substring = true).assertExists()
    }

    @Test
    fun page_theOnlyDayIsLocked() = runComposeUiTest {
        setContent { ReminderContent(showing(six.copy(days = setOf(DayOfWeek.MONDAY))), {}, {}, {}) }
        onNodeWithContentDescription("Monday").assertIsOn().assertIsNotEnabled()
        onNodeWithContentDescription("Tuesday").assertIsOff().assertIsEnabled()
    }

    @Test
    fun page_choosesASankalpa() = runComposeUiTest {
        runBlocking { vows.create(vow) }
        repository.saved.value = listOf(six)
        setContent { ReminderScreen(onBack = {}, viewModel = viewModel()) }
        onNodeWithText("For: Any japa").performClick()
        onNodeWithText("is left out once that day", substring = true).assertExists()
        onNodeWithText("Morning").performClick()
        onNodeWithText("For: Morning").assertExists()
        assertEquals(1L, repository.saved.value.single().vowId)
    }

    @Test
    fun page_saysWhenItsSankalpaIsOverOrIsNeverLeftOut() = runComposeUiTest {
        val state = showing(six.copy(vowId = 9)).copy(skipsKeptDays = false)
        setContent { ReminderContent(state, {}, {}, {}) }
        onNodeWithText("doesn’t come any more", substring = true).assertExists()
        onNodeWithText("For: a sankalpa that has ended").performClick()
        onNodeWithText("It also comes on days when you have ticked", substring = true).assertExists()
    }

    @Test
    fun page_atTheLimitSaysSoInsteadOfAdding() = runComposeUiTest {
        val all = (1L..MAX_REMINDERS).map { six.copy(id = it) }.toTypedArray()
        setContent { ReminderContent(showing(*all), {}, {}, {}) }
        onNodeWithTag(ReminderTags.ADD).assertDoesNotExist()
        onNodeWithText("You can have up to 8 reminders.").assertExists()
    }

    @Test
    fun page_cancellingThePickerChangesNothing() = runComposeUiTest {
        setContent { ReminderScreen(onBack = {}, viewModel = viewModel()) }
        onNodeWithTag(ReminderTags.ADD).performClick()
        onNodeWithText("Cancel").performClick()
        onNodeWithTag(ReminderTags.TIME_OK).assertDoesNotExist()
        assertTrue(repository.saved.value.isEmpty())
    }

    @Test
    fun page_refusedAndRemovedPermissionEachExplainHowToAllowIt() {
        val refused = showing(six.copy(isOn = false)).copy(isAllowed = false, wasRefused = true)
        val removed = showing(six).copy(isAllowed = false)
        listOf(refused to "The reminder is off", removed to "Your reminders are on").forEach { (state, text) ->
            var opened = 0
            runComposeUiTest {
                setContent { ReminderContent(state, {}, onOpenSettings = { opened++ }, onIntent = {}) }
                onNodeWithText(text, substring = true).assertExists()
                onNodeWithTag(ReminderTags.OPEN_SETTINGS).performScrollTo().performClick()
            }
            assertEquals(1, opened)
        }
    }

    @Test
    fun page_notAllowedButNeverAsked_showsNoWarning() = runComposeUiTest {
        setContent { ReminderContent(showing().copy(isAllowed = false), {}, {}, {}) }
        onNodeWithTag(ReminderTags.WARNING).assertDoesNotExist()
    }

    @Test
    fun page_saysThatRemindersCanBeLateUntilExactOnesAreAllowed() = runComposeUiTest {
        controller.exact = false
        val vm = viewModel()
        setContent { ReminderScreen(onBack = {}, viewModel = vm) }
        onNodeWithTag(ReminderTags.OPEN_EXACT_SETTINGS).performScrollTo().performClick()
        assertEquals(1, controller.settingsOpened)

        controller.exact = true
        vm.onIntent(ReminderIntent.Resumed)
        onNodeWithTag(ReminderTags.EXACT_NOTE).assertDoesNotExist()
    }

    @Test
    fun page_withoutNotifications_asksForThoseFirst() = runComposeUiTest {
        setContent { ReminderContent(showing(six).copy(isAllowed = false, isExact = false), {}, {}, {}) }
        onNodeWithTag(ReminderTags.WARNING).assertExists()
        onNodeWithTag(ReminderTags.EXACT_NOTE).assertDoesNotExist()
    }

    @Test
    fun page_failedSaveShowsAMessage() = runComposeUiTest {
        repository.failWrites = true
        setContent { ReminderScreen(onBack = {}, viewModel = viewModel()) }
        onNodeWithTag(ReminderTags.ADD).performClick()
        onNodeWithTag(ReminderTags.TIME_OK).performClick()
        onNodeWithText("Couldn't save", substring = true).assertExists()
    }

    // --- Android permission ---

    @Test
    fun permission_asksAndroid13ForNotifications() = runComposeUiTest {
        controller.allowed = false
        setContent { ReminderScreen(onBack = {}, viewModel = viewModel()) }
        onNodeWithTag(ReminderTags.ADD).performClick()
        onNodeWithTag(ReminderTags.TIME_OK).performClick()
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
        onNodeWithTag(ReminderTags.ADD).performClick()
        onNodeWithTag(ReminderTags.TIME_OK).performClick()
        onNodeWithTag(ReminderTags.OPEN_SETTINGS).performScrollTo().performClick()
        val intent: Intent = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, intent.action)
    }
}
