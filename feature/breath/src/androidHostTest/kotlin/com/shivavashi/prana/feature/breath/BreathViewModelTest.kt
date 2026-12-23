package com.shivavashi.prana.feature.breath

import androidx.lifecycle.SavedStateHandle
import com.shivavashi.prana.domain.repository.SettingsRepository
import com.shivavashi.prana.domain.usecase.GetBreathChoicesUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.SaveBreathChoicesUseCase
import com.shivavashi.prana.model.BreathChoices
import com.shivavashi.prana.testing.FakeBreathRepository
import com.shivavashi.prana.testing.FakeSettingsRepository
import com.shivavashi.prana.testing.Readers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.testTimeSource
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** A session's course, on a clock the test moves. */
@OptIn(ExperimentalCoroutinesApi::class)
class BreathViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val readers = Readers()
    private val settings = FakeSettingsRepository()
    private val breath = FakeBreathRepository()

    @BeforeTest
    fun setMain() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    private fun TestScope.closedPage(
        clock: TimeSource = testTimeSource,
        saved: SavedStateHandle = SavedStateHandle(),
    ) = BreathViewModel(
        ObserveCounterSettingsUseCase(
            object : SettingsRepository by settings {
                override fun observe() = readers.count(settings.observe())
            },
        ),
        GetBreathChoicesUseCase(breath),
        SaveBreathChoicesUseCase(breath),
        clock,
        saved,
    )

    /** With its page open for the whole test. */
    private fun TestScope.viewModel(clock: TimeSource = testTimeSource) =
        closedPage(clock).also { it.state.launchIn(backgroundScope) }

    private fun TestScope.pass(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    @Test
    fun openedForARhythm_itIsChosenOnce_withTheLastTimes() = runTest(dispatcher) {
        breath.saved = BreathChoices("BOX", boxSeconds = 6, omSeconds = 21, minutes = 10.0)
        val saved = SavedStateHandle(mapOf("pattern" to "OM"))
        val vm = closedPage(saved = saved)
        backgroundScope.launch { vm.state.collect {} }
        runCurrent()
        assertEquals(BreathPattern.OM, vm.state.value.pattern)
        assertEquals(10.0, vm.state.value.minutes)
        assertEquals(21, vm.state.value.omSeconds)
        assertEquals(BreathStatus.SETUP, vm.state.value.status)

        // The system closed the app after another choice, and the page comes back.
        vm.onIntent(BreathIntent.ChoosePattern(BreathPattern.EVEN))
        runCurrent()
        val again = closedPage(saved = saved)
        backgroundScope.launch { again.state.collect {} }
        runCurrent()
        assertEquals(BreathPattern.EVEN, again.state.value.pattern)
    }

    @Test
    fun choices_changeTheSessionUntilItStarts() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onIntent(BreathIntent.ChoosePattern(BreathPattern.BOX))
        vm.onIntent(BreathIntent.ChangeMinutes("5"))
        vm.onIntent(BreathIntent.Start)
        vm.onIntent(BreathIntent.ChoosePattern(BreathPattern.OM))
        vm.onIntent(BreathIntent.ChangeMinutes("10"))
        assertEquals(BreathPattern.BOX, vm.state.value.pattern)
        assertEquals(5.0, vm.state.value.minutes)
        vm.onIntent(BreathIntent.Stop)
    }

    @Test
    fun anyLengthUpToAnHour_canBeTyped() = runTest(dispatcher) {
        val vm = viewModel()
        listOf("", ".", "0", "0.09", "60.01", "61").forEach {
            vm.onIntent(BreathIntent.ChangeMinutes(it))
            vm.onIntent(BreathIntent.Start)
            assertEquals(BreathStatus.SETUP, vm.state.value.status, "\"$it\"")
        }
        vm.onIntent(BreathIntent.ChangeMinutes("1a7"))
        vm.onIntent(BreathIntent.Start)
        assertEquals(17.0, vm.state.value.minutes)
        // 17 minutes is 127.5 even breaths, so it ends with the 128th.
        assertEquals(1024.seconds, vm.state.value.length)
        vm.onIntent(BreathIntent.Stop)
    }

    @Test
    fun aTenthOfAMinute_isOneBreath() = runTest(dispatcher) {
        val vm = viewModel()
        listOf("0.1", "0,1", ".1").forEach {
            vm.onIntent(BreathIntent.ChangeMinutes(it))
            assertEquals(0.1, vm.state.value.minutes, it)
        }
        vm.onIntent(BreathIntent.Start)
        pass(7.seconds)
        assertEquals(BreathStatus.RUNNING, vm.state.value.status)
        pass(1.seconds)
        assertEquals(BreathStatus.FINISHED, vm.state.value.status)
    }

    @Test
    fun boxSeconds_setThePhasesAndTheLength() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onIntent(BreathIntent.ChoosePattern(BreathPattern.BOX))
        vm.onIntent(BreathIntent.ChangeBoxSeconds("7s"))
        vm.onIntent(BreathIntent.Start)
        // 3 minutes is 6.4 breaths of 28 seconds, so it ends with the 7th.
        assertEquals(196.seconds, vm.state.value.length)
        pass(6.seconds)
        assertEquals(BreathPhase.INHALE, vm.state.value.moment.phase)
        pass(1.seconds)
        assertEquals(BreathPhase.HOLD, vm.state.value.moment.phase)
        assertEquals(2, vm.state.value.cues)
        vm.onIntent(BreathIntent.ChangeBoxSeconds("5"))
        assertEquals(7, vm.state.value.boxSeconds)
        vm.onIntent(BreathIntent.Stop)
    }

    @Test
    fun boxSecondsOutOfRange_stopOnlyABoxBreathFromStarting() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onIntent(BreathIntent.ChoosePattern(BreathPattern.BOX))
        listOf("", "1", "21").forEach {
            vm.onIntent(BreathIntent.ChangeBoxSeconds(it))
            vm.onIntent(BreathIntent.Start)
            assertEquals(BreathStatus.SETUP, vm.state.value.status, "\"$it\"")
        }
        listOf("2", "20").forEach {
            vm.onIntent(BreathIntent.ChangeBoxSeconds(it))
            assertTrue(vm.state.value.canStart, it)
        }
        vm.onIntent(BreathIntent.ChangeBoxSeconds("21"))
        vm.onIntent(BreathIntent.ChoosePattern(BreathPattern.EVEN))
        assertTrue(vm.state.value.canStart)
    }

    @Test
    fun omSeconds_setTheSoundsAndCueEachOne() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onIntent(BreathIntent.ChoosePattern(BreathPattern.OM))
        vm.onIntent(BreathIntent.ChooseOmSeconds(7))
        vm.onIntent(BreathIntent.Start)
        // 3 minutes is exactly 12 breaths of 15 seconds.
        assertEquals(180.seconds, vm.state.value.length)
        val sounds = listOf(4, 1, 2, 4).map { seconds ->
            pass(seconds.seconds)
            vm.state.value.moment.phase
        }
        assertEquals(
            listOf(BreathPhase.CHANT_A, BreathPhase.CHANT_U, BreathPhase.CHANT_M, BreathPhase.REST),
            sounds,
        )
        assertEquals(5, vm.state.value.cues)
        vm.onIntent(BreathIntent.ChooseOmSeconds(21))
        assertEquals(7, vm.state.value.omSeconds)
        vm.onIntent(BreathIntent.Stop)
    }

    @Test
    fun choices_areThereTheNextTime() = runTest(dispatcher) {
        val vm = viewModel()
        assertNull(breath.saved)
        vm.onIntent(BreathIntent.ChoosePattern(BreathPattern.OM))
        vm.onIntent(BreathIntent.ChooseOmSeconds(21))
        vm.onIntent(BreathIntent.ChangeBoxSeconds("6"))
        vm.onIntent(BreathIntent.ChangeMinutes("0.5"))
        runCurrent()
        assertEquals(BreathChoices("OM", boxSeconds = 6, omSeconds = 21, minutes = 0.5), breath.saved)

        val next = viewModel().state.value
        assertEquals(BreathPattern.OM, next.pattern)
        assertEquals(listOf("6", "0.5"), listOf(next.typedBoxSeconds, next.typedMinutes))
        assertEquals(21, next.omSeconds)
    }

    @Test
    fun aNumberThatMakesNoSense_isNotRemembered() = runTest(dispatcher) {
        breath.saved = BreathChoices("BOX", boxSeconds = 6, omSeconds = 14, minutes = 5.0)
        val vm = viewModel()
        assertEquals("5", vm.state.value.typedMinutes)
        vm.onIntent(BreathIntent.ChangeMinutes("0"))
        vm.onIntent(BreathIntent.ChangeBoxSeconds(""))
        vm.onIntent(BreathIntent.ChoosePattern(BreathPattern.EVEN))
        runCurrent()
        assertEquals(BreathChoices("EVEN", boxSeconds = 6, omSeconds = 14, minutes = 5.0), breath.saved)
    }

    @Test
    fun rememberedChoicesThatAreGone_fallBackToTheUsualOnes() = runTest(dispatcher) {
        breath.saved = BreathChoices("GONE", boxSeconds = 4, omSeconds = 10, minutes = 3.0)
        val state = viewModel().state.value
        assertEquals(BreathPattern.EVEN, state.pattern)
        assertEquals(DEFAULT_OM_SECONDS, state.omSeconds)
    }

    @Test
    fun running_followsTheClockAndCuesEachPhase() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onIntent(BreathIntent.Start)
        assertEquals(1, vm.state.value.cues)
        pass(3.seconds)
        assertEquals(3.seconds, vm.state.value.elapsed)
        assertEquals(1, vm.state.value.cues)
        pass(1.seconds)
        assertEquals(BreathPhase.EXHALE, vm.state.value.moment.phase)
        assertEquals(2, vm.state.value.cues)
        vm.onIntent(BreathIntent.Stop)
    }

    @Test
    fun lateTicks_doNotAddUp() = runTest(dispatcher) {
        // Real time runs 1.5 times as fast as the ticks believe.
        val base = testTimeSource
        val fast = object : TimeSource {
            val start = base.markNow()
            fun now() = start.elapsedNow() * 1.5
            override fun markNow() = object : ComparableTimeMark {
                val at = now()
                override fun elapsedNow() = now() - at
                override fun plus(duration: Duration) = error("not used")
                override fun minus(other: ComparableTimeMark) = error("not used")
                override fun equals(other: Any?) = this === other
                override fun hashCode() = at.hashCode()
            }
        }
        val vm = viewModel(fast)
        vm.onIntent(BreathIntent.Start)
        pass(20.seconds)
        assertEquals(30.seconds, vm.state.value.elapsed)
        vm.onIntent(BreathIntent.Stop)
    }

    @Test
    fun pause_stopsTheClockAndResumeGoesOnWithoutANewCue() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onIntent(BreathIntent.Start)
        pass(2_050.milliseconds)
        vm.onIntent(BreathIntent.Pause)
        assertEquals(BreathStatus.PAUSED, vm.state.value.status)
        assertEquals(2_050.milliseconds, vm.state.value.elapsed)
        pass(1.hours)
        assertEquals(2_050.milliseconds, vm.state.value.elapsed)
        vm.onIntent(BreathIntent.Start)
        pass(1.seconds)
        assertEquals(3_050.milliseconds, vm.state.value.elapsed)
        assertEquals(1, vm.state.value.cues)
        vm.onIntent(BreathIntent.Stop)
    }

    @Test
    fun session_finishesAtItsLengthWithOneLastCue() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onIntent(BreathIntent.Start)
        pass(183.seconds)
        assertEquals(BreathStatus.RUNNING, vm.state.value.status)
        assertEquals(46, vm.state.value.cues) // 23 breaths of two phases
        pass(1.seconds)
        assertEquals(BreathStatus.FINISHED, vm.state.value.status)
        assertEquals(Duration.ZERO, vm.state.value.remaining)
        assertEquals(47, vm.state.value.cues)
        pass(1.hours)
        assertEquals(47, vm.state.value.cues)
    }

    @Test
    fun pausingAfterTheEnd_finishesInstead() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onIntent(BreathIntent.Start)
        advanceTimeBy(184.seconds) // the last tick is due but hasn't run
        vm.onIntent(BreathIntent.Pause)
        assertEquals(BreathStatus.FINISHED, vm.state.value.status)
        vm.onIntent(BreathIntent.Pause)
        vm.onIntent(BreathIntent.Start)
        assertEquals(BreathStatus.FINISHED, vm.state.value.status)
    }

    @Test
    fun stop_goesBackToTheSameChoices() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onIntent(BreathIntent.ChoosePattern(BreathPattern.OM))
        vm.onIntent(BreathIntent.Start)
        pass(5.seconds)
        vm.onIntent(BreathIntent.Stop)
        pass(5.seconds)
        assertEquals(BreathStatus.SETUP, vm.state.value.status)
        assertEquals(Duration.ZERO, vm.state.value.elapsed)
        assertEquals(BreathPattern.OM, vm.state.value.pattern)
    }

    @Test
    fun haptics_followTheAppSetting() = runTest(dispatcher) {
        val vm = viewModel()
        assertTrue(vm.state.value.haptics)
        settings.update { it.copy(haptics = false) }
        runCurrent()
        assertFalse(vm.state.value.haptics)
    }

    @Test
    fun aPausedSession_waitsForThePageWithoutReadingAnything() = runTest(dispatcher) {
        val vm = closedPage()
        assertEquals(0, readers.now)
        val page = vm.state.launchIn(backgroundScope)
        vm.onIntent(BreathIntent.Start)
        pass(5.seconds)
        // As the page does when the app is left.
        page.cancel()
        vm.onIntent(BreathIntent.Pause)
        pass(1.hours)
        assertEquals(0, readers.now)
        settings.update { it.copy(haptics = false) }

        vm.state.launchIn(backgroundScope)
        assertEquals(1, readers.now)
        assertEquals(BreathStatus.PAUSED, vm.state.value.status)
        assertEquals(5.seconds, vm.state.value.elapsed)
        assertFalse(vm.state.value.haptics)
        val cues = vm.state.value.cues
        vm.onIntent(BreathIntent.Start)
        pass(2.seconds)
        assertEquals(7.seconds, vm.state.value.elapsed)
        assertEquals(cues, vm.state.value.cues)
        vm.onIntent(BreathIntent.Stop)
    }

    @Test
    fun hindiDigits_countAsTheSameNumbers() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onIntent(BreathIntent.ChangeMinutes("१२.५"))
        assertEquals("12.5", vm.state.value.typedMinutes)
        assertTrue(vm.state.value.canStart)
        vm.onIntent(BreathIntent.ChangeBoxSeconds("६"))
        assertEquals(6, vm.state.value.boxSeconds)
    }
}
