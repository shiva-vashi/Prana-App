package com.shivavashi.prana.feature.silence

import androidx.lifecycle.SavedStateHandle
import com.shivavashi.prana.domain.usecase.CountThoughtUseCase
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.domain.usecase.DeleteSilenceUseCase
import com.shivavashi.prana.domain.usecase.EndSilenceUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.ObserveSilenceUseCase
import com.shivavashi.prana.domain.usecase.SaveSilenceUseCase
import com.shivavashi.prana.domain.usecase.SilenceMetric
import com.shivavashi.prana.domain.usecase.SilenceRange
import com.shivavashi.prana.domain.usecase.StartSilenceUseCase
import com.shivavashi.prana.model.MIN_SILENCE_SECONDS
import com.shivavashi.prana.model.SilenceSession
import com.shivavashi.prana.testing.FakeClock
import com.shivavashi.prana.testing.FakeSettingsRepository
import com.shivavashi.prana.testing.FakeSilenceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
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
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The silence page and its insights, from choosing a length to editing a past sitting. */
@OptIn(ExperimentalCoroutinesApi::class)
class SilenceViewModelsTest {

    private val dispatcher = StandardTestDispatcher()
    private val today = LocalDate(2026, 12, 22)
    private val repository = FakeSilenceRepository()
    private val settings = FakeSettingsRepository()
    private val alarm = FakeSilenceAlarm()

    @BeforeTest
    fun setMain() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    private fun TestScope.viewModel(
        isWatched: Boolean = true,
        saved: SavedStateHandle = SavedStateHandle(),
    ): SilenceViewModel {
        val clock = testClock()
        val vm = SilenceViewModel(
            ObserveSilenceUseCase(repository),
            ObserveCounterSettingsUseCase(settings),
            StartSilenceUseCase(repository, { today }, clock),
            CountThoughtUseCase(repository, clock),
            EndSilenceUseCase(repository, clock),
            alarm,
            clock,
            saved,
        )
        if (isWatched) backgroundScope.launch { vm.state.collect {} }
        runCurrent()
        return vm
    }

    private fun TestScope.formViewModel(saved: SavedStateHandle = SavedStateHandle()): SilenceFormViewModel {
        val vm = SilenceFormViewModel(
            ObserveSilenceUseCase(repository),
            SaveSilenceUseCase(repository),
            DeleteSilenceUseCase(repository),
            saved,
        )
        backgroundScope.launch { vm.state.collect {} }
        runCurrent()
        return vm
    }

    private fun TestScope.send(vm: SilenceViewModel, vararg intents: SilenceIntent) = intents.forEach {
        vm.onIntent(it)
        runCurrent()
    }

    private fun TestScope.send(vm: SilenceFormViewModel, vararg intents: SilenceFormIntent) = intents.forEach {
        vm.onIntent(it)
        runCurrent()
    }

    @Test
    fun setup_takesPartsOfAMinute() = runTest(dispatcher) {
        val vm = viewModel()
        listOf(
            "0.1" to 6,
            "0,1" to 6,
            ".5" to 30,
            "1.5" to 90,
            "12.345" to 740,
            "1.2.3" to 72,
            "5." to 300,
            "180" to 10_800,
            "0.09" to null,
            "180.02" to null,
            "." to null,
        ).forEach { (typed, seconds) ->
            send(vm, SilenceIntent.ChangeMinutes(typed))
            assertEquals(seconds, vm.state.value.seconds, "typed $typed")
        }
    }

    @Test
    fun hindiDigits_countAsTheSameNumbers() = runTest(dispatcher) {
        val vm = viewModel()
        send(vm, SilenceIntent.ChangeMinutes("१२.५"))
        assertEquals("12.5", vm.state.value.typedMinutes)
        assertEquals(750, vm.state.value.seconds)
    }

    @Test
    fun aHiddenPage_stopsTickingAndIsRightAtOnceWhenItReturns() = runTest(dispatcher) {
        val vm = viewModel(isWatched = false)
        val page = backgroundScope.launch { vm.state.collect {} }
        runCurrent()
        send(vm, SilenceIntent.Start)
        page.cancel()
        advanceTimeBy(1.minutes)
        assertTrue(vm.state.value.remaining > 9.minutes + 50.seconds)
        backgroundScope.launch { vm.state.collect {} }
        runCurrent()
        assertEquals(9.minutes, vm.state.value.remaining)
    }

    @Test
    fun setup_offersTheLastLengthToTheSecond() = runTest(dispatcher) {
        val vm = viewModel()
        mapOf(6 to "0.1", 90 to "1.5", 600 to "10", 63 to "1.05").forEach { (seconds, text) ->
            repository.sessions.value = listOf(SilenceSession(1, T0, today, seconds, seconds, thoughts = 0))
            runCurrent()
            assertEquals(text, vm.state.value.typedMinutes)
        }
        (MIN_SILENCE_SECONDS..10_800).forEach { seconds ->
            repository.sessions.value = listOf(SilenceSession(1, T0, today, seconds, seconds, thoughts = 0))
            runCurrent()
            assertEquals(seconds, vm.state.value.seconds)
        }
    }

    @Test
    fun aWholeSitting_countsDownRingsAndSavesItsForm() = runTest(dispatcher) {
        val vm = viewModel()
        val form = formViewModel()
        assertEquals("10", vm.state.value.typedMinutes)
        send(vm, SilenceIntent.ChangeMinutes("5x"), SilenceIntent.Start)
        assertEquals(SilenceStatus.RUNNING, vm.state.value.status)
        advanceTimeBy(2.minutes)
        runCurrent()
        assertEquals(3.minutes, vm.state.value.remaining)
        advanceTimeBy(3.minutes)
        runCurrent()
        assertEquals(SilenceStatus.RINGING, vm.state.value.status)
        send(vm, SilenceIntent.End)
        assertEquals(SilenceStatus.FORM, vm.state.value.status)
        send(form, SilenceFormIntent.Change(SilenceForm("9", "5", "windy")), SilenceFormIntent.Save)
        assertEquals(SilenceStatus.SETUP, vm.state.value.status)
        assertEquals(SilenceFormState(), form.state.value)
        assertEquals("5", vm.state.value.typedMinutes)
        with(repository.sessions.value.single()) {
            assertEquals(listOf(300, 9, 5), listOf(actualSeconds, thoughts, attempts))
            assertEquals("windy", note)
        }
    }

    @Test
    fun taps_fillInTheThoughtsAndCanBeChanged() = runTest(dispatcher) {
        val vm = viewModel()
        val form = formViewModel()
        send(vm, SilenceIntent.CountThought, SilenceIntent.Start)
        repeat(3) {
            advanceTimeBy(1.minutes)
            send(vm, SilenceIntent.CountThought)
        }
        assertEquals(listOf(60, 120, 180), vm.state.value.session?.taps)
        advanceTimeBy(10.minutes)
        runCurrent()
        // The bell rings: a tap to close it is no thought.
        send(vm, SilenceIntent.CountThought, SilenceIntent.End)
        assertEquals(SilenceForm(typedThoughts = "3"), form.state.value.form)
        send(form, SilenceFormIntent.Change(form.state.value.form.copy(typedThoughts = "4")), SilenceFormIntent.Save)
        assertEquals(4, repository.sessions.value.single().thoughts)
        send(vm, SilenceIntent.Start, SilenceIntent.End)
        assertEquals(SilenceForm(), form.state.value.form)
    }

    @Test
    fun taps_areStillThereWhenThePageIsOpenedAgain() = runTest(dispatcher) {
        send(viewModel(), SilenceIntent.Start, SilenceIntent.CountThought)
        val reopened = viewModel()
        send(reopened, SilenceIntent.CountThought, SilenceIntent.End)
        assertEquals("2", formViewModel().state.value.form.typedThoughts)
    }

    @Test
    fun haptics_followTheSetting() = runTest(dispatcher) {
        val vm = viewModel()
        assertTrue(vm.state.value.haptics)
        settings.update { it.copy(haptics = false) }
        runCurrent()
        assertFalse(vm.state.value.haptics)
    }

    @Test
    fun theLastLength_isOfferedAgain() = runTest(dispatcher) {
        repository.start(T0, today, 25 * 60)
        repository.end(1, 60)
        repository.save(1, 0, 0, "")
        assertEquals("25", viewModel().state.value.typedMinutes)
    }

    @Test
    fun anImpossibleLength_cannotStart() = runTest(dispatcher) {
        val vm = viewModel()
        listOf("", "0", "181").forEach {
            send(vm, SilenceIntent.ChangeMinutes(it), SilenceIntent.Start)
            assertEquals(SilenceStatus.SETUP, vm.state.value.status, "\"$it\"")
        }
    }

    @Test
    fun endingEarly_asksForTheFormWithTheTimeSat() = runTest(dispatcher) {
        val vm = viewModel()
        send(vm, SilenceIntent.Start)
        advanceTimeBy(90.seconds)
        send(vm, SilenceIntent.End)
        assertEquals(SilenceStatus.FORM, vm.state.value.status)
        val form = formViewModel()
        assertEquals(90, form.state.value.session?.actualSeconds)
        send(form, SilenceFormIntent.Change(SilenceForm("7")), SilenceFormIntent.Discard)
        assertEquals(SilenceStatus.SETUP, vm.state.value.status)
        assertEquals(emptyList(), repository.sessions.value)
        assertEquals(SilenceFormState(), form.state.value)
    }

    @Test
    fun theForm_waitsUntilTheSittingIsOver() = runTest(dispatcher) {
        val vm = viewModel()
        val form = formViewModel()
        send(vm, SilenceIntent.Start)
        send(form, SilenceFormIntent.Save, SilenceFormIntent.Discard)
        assertEquals(SilenceFormState(), form.state.value)
        assertEquals(SilenceStatus.RUNNING, vm.state.value.status)
        send(vm, SilenceIntent.End)
        assertEquals(repository.sessions.value.single(), form.state.value.session)
    }

    @Test
    fun whatWasTyped_isThereAgainAfterTheSystemClosedTheApp() = runTest(dispatcher) {
        val saved = SavedStateHandle()
        val formSaved = SavedStateHandle()
        send(viewModel(saved = saved), SilenceIntent.ChangeMinutes("7."))
        val second = viewModel(saved = saved)
        assertEquals("7.", second.state.value.typedMinutes)

        val form = SilenceForm("3", "", "wind & rain")
        send(second, SilenceIntent.Start, SilenceIntent.End)
        send(formViewModel(formSaved), SilenceFormIntent.Change(form))
        val third = formViewModel(formSaved)
        assertEquals(form, third.state.value.form)

        // A saved form isn't offered for the next sitting.
        send(third, SilenceFormIntent.Change(form.copy(typedAttempts = "1")), SilenceFormIntent.Save)
        send(viewModel(saved = saved), SilenceIntent.Start, SilenceIntent.End)
        assertEquals(SilenceForm(), formViewModel(formSaved).state.value.form)
    }

    @Test
    fun aFormWithoutANumber_isNotSaved() = runTest(dispatcher) {
        val vm = viewModel()
        send(vm, SilenceIntent.Start, SilenceIntent.End)
        send(formViewModel(), SilenceFormIntent.Change(SilenceForm(typedThoughts = "")), SilenceFormIntent.Save)
        assertEquals(SilenceStatus.FORM, vm.state.value.status)
    }

    @Test
    fun aFailedSaveOrDiscard_keepsTheFormAndSaysSo() = runTest(dispatcher) {
        send(viewModel(), SilenceIntent.Start, SilenceIntent.End)
        val saved = SavedStateHandle()
        val vm = formViewModel(saved)
        val form = SilenceForm("3", "1", "calm")
        send(vm, SilenceFormIntent.Change(form))
        repository.failWrites = true
        listOf(SilenceFormIntent.Save, SilenceFormIntent.Discard).forEach {
            send(vm, it)
            assertTrue(vm.state.value.hasError, "$it")
            assertEquals(form, vm.state.value.form)
            assertEquals(form, formViewModel(saved).state.value.form)
            send(vm, SilenceFormIntent.DismissError)
            assertFalse(vm.state.value.hasError)
        }
        repository.failWrites = false
        send(vm, SilenceFormIntent.Save)
        assertEquals(3, repository.sessions.value.single().thoughts)
    }

    @Test
    fun aFailedStart_saysSo() = runTest(dispatcher) {
        val vm = viewModel()
        repository.failWrites = true
        send(vm, SilenceIntent.Start)
        assertTrue(vm.state.value.hasError)
        assertEquals(SilenceStatus.SETUP, vm.state.value.status)
        send(vm, SilenceIntent.DismissError)
        assertFalse(vm.state.value.hasError)
    }

    @Test
    fun permissions_areReadWheneverThePageIsShown() = runTest(dispatcher) {
        val vm = viewModel()
        alarm.allowed = false
        alarm.exact = false
        send(vm, SilenceIntent.Shown, SilenceIntent.OpenExactSettings)
        assertFalse(vm.state.value.isAllowed || vm.state.value.isExact)
        assertEquals(1, alarm.settingsOpened)
    }

    @Test
    fun insights_followTheChoicesAndEdits() = runTest(dispatcher) {
        repository.start(T0, today, 600)
        repository.end(1, 600)
        repository.save(1, 4, 2, "")
        val vm = SilenceInsightsViewModel(
            ObserveSilenceUseCase(repository),
            SaveSilenceUseCase(repository),
            DeleteSilenceUseCase(repository),
            CurrentDay(FakeClock(today)) { TimeZone.UTC },
        )
        backgroundScope.launch { vm.state.collect {} }
        fun send(intent: SilenceInsightsIntent) {
            vm.onIntent(intent)
            runCurrent()
        }
        runCurrent()
        assertEquals(SilenceRange.YEAR, vm.state.value.range)
        assertEquals(4.0, vm.state.value.points.last().value)

        send(SilenceInsightsIntent.ChooseMetric(SilenceMetric.ATTEMPTS))
        send(SilenceInsightsIntent.ChooseRange(SilenceRange.MONTH))
        send(SilenceInsightsIntent.Edit(1, SilenceForm("0", "7", "edited")))
        assertEquals(30, vm.state.value.points.size)
        assertEquals(7.0, vm.state.value.points.last().value)
        assertEquals(1, vm.state.value.stats.withoutThoughts)
        send(SilenceInsightsIntent.Edit(1, SilenceForm("", "1")))
        assertEquals(7, vm.state.value.sessions.single().attempts)

        repository.failWrites = true
        send(SilenceInsightsIntent.Delete(1))
        assertTrue(vm.state.value.hasError)
        repository.failWrites = false
        send(SilenceInsightsIntent.DismissError)
        send(SilenceInsightsIntent.Delete(1))
        assertEquals(emptyList(), vm.state.value.sessions)
        assertFalse(vm.state.value.hasError)
    }
}
