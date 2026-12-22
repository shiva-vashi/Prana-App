package com.shivavashi.prana.feature.breath

import android.app.Application
import android.content.Context
import android.os.VibratorManager
import android.provider.Settings
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** The page in each status, and what its buttons, vibrations and screen lock do. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class BreathScreenTest {

    private val sent = mutableListOf<BreathIntent>()
    private var state by mutableStateOf(BreathState())
    private lateinit var view: View
    private val running = BreathState(status = BreathStatus.RUNNING, elapsed = 5.seconds, cues = 2)

    private val vibrator = (
        RuntimeEnvironment.getApplication()
            .getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        ).defaultVibrator

    private fun lastPulseMs() = shadowOf(vibrator).milliseconds

    private fun ComposeUiTest.show(initial: BreathState) {
        state = initial
        setContent {
            view = LocalView.current
            BreathScreen(state, sent::add, onBack = {})
        }
    }

    private fun ComposeUiTest.update(next: BreathState) {
        state = next
        waitForIdle()
    }

    @Test
    fun setup_offersEveryRhythmAndLengthWithTheSafetyNote() = runComposeUiTest {
        show(BreathState())
        onNodeWithTag(BreathTags.PATTERN_PREFIX + "EVEN").assertIsSelected()
        onNodeWithTag(BreathTags.MINUTES_PREFIX + "3").assertIsSelected()
        onNodeWithText("If you feel dizzy, stop and breathe normally.").assertExists()
        onNodeWithTag(BreathTags.PATTERN_PREFIX + "OM").performScrollTo().performClick()
        onNodeWithTag(BreathTags.MINUTES_PREFIX + "10").performScrollTo().performClick()
        onNodeWithTag(BreathTags.START).performClick()
        assertEquals(
            listOf(
                BreathIntent.ChoosePattern(BreathPattern.OM),
                BreathIntent.ChangeMinutes("10"),
                BreathIntent.Start,
            ),
            sent,
        )
    }

    @Test
    fun running_showsThePhaseItsSecondsAndTheTimeLeft() = runComposeUiTest {
        show(running)
        onNodeWithTag(BreathTags.PHASE).assertTextEquals("Breathe out")
        onNodeWithTag(BreathTags.SECONDS).assertTextEquals("3")
        onNodeWithTag(BreathTags.TIME_LEFT).assertTextEquals("2:59 left")
        onNodeWithTag(BreathTags.PAUSE).performClick()
        onNodeWithTag(BreathTags.STOP).performClick()
        assertEquals(listOf(BreathIntent.Pause, BreathIntent.Stop), sent)
    }

    @Test
    fun everyPhase_hasItsName() = runComposeUiTest {
        show(running.copy(pattern = BreathPattern.BOX))
        onNodeWithTag(BreathTags.PHASE).assertTextEquals("Hold")
        listOf(4 to "A", 6 to "U", 10 to "M", 18 to "Rest").forEach { (second, name) ->
            update(running.copy(pattern = BreathPattern.OM, elapsed = second.seconds))
            onNodeWithTag(BreathTags.PHASE).assertTextEquals(name)
        }
        update(running.copy(elapsed = 0.seconds))
        onNodeWithTag(BreathTags.PHASE).assertTextEquals("Breathe in")
    }

    @Test
    fun screenReader_hearsPhasesButNotSeconds() = runComposeUiTest {
        show(running)
        onNodeWithTag(BreathTags.PHASE)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        onNodeWithTag(BreathTags.SECONDS)
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
    }

    @Test
    fun paused_offersResume() = runComposeUiTest {
        show(running.copy(status = BreathStatus.PAUSED))
        onNodeWithTag(BreathTags.PHASE).assertTextEquals("Paused")
        onNodeWithTag(BreathTags.PAUSE).assertTextEquals("Resume").performClick()
        assertEquals(listOf<BreathIntent>(BreathIntent.Start), sent)
    }

    @Test
    fun finished_endsQuietly() = runComposeUiTest {
        show(running.copy(status = BreathStatus.FINISHED))
        onNodeWithText("Session complete").assertExists()
        onNodeWithTag(BreathTags.STOP).performClick()
        assertEquals(listOf<BreathIntent>(BreathIntent.Stop), sent)
        onNodeWithContentDescription("Back").assertExists()
    }

    @Test
    fun screenStaysOn_onlyWhileRunning() = runComposeUiTest {
        show(running)
        waitForIdle()
        assertTrue(view.keepScreenOn)
        update(running.copy(status = BreathStatus.PAUSED))
        assertFalse(view.keepScreenOn)
    }

    @Test
    fun phases_pulseShortAndTheEndLong() = runComposeUiTest {
        show(running.copy(haptics = true))
        waitForIdle()
        assertEquals(0, lastPulseMs())
        update(state.copy(cues = 3))
        assertEquals(70, lastPulseMs())
        update(state.copy(cues = 4, status = BreathStatus.FINISHED))
        assertEquals(150, lastPulseMs())
    }

    @Test
    fun hapticsOff_neverVibrates() = runComposeUiTest {
        show(running)
        update(state.copy(cues = 3))
        update(state.copy(cues = 4, status = BreathStatus.FINISHED))
        assertEquals(0, lastPulseMs())
    }

    @Test
    fun reducedMotion_stillGuidesWithTextAndSeconds() = runComposeUiTest {
        Settings.Global.putFloat(
            RuntimeEnvironment.getApplication().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            0f,
        )
        show(running)
        onNodeWithTag(BreathTags.PHASE).assertTextEquals("Breathe out")
        onNodeWithTag(BreathTags.SECONDS).assertTextEquals("3")
    }

    @Test
    fun boxSeconds_areAskedForOnlyWithABoxBreath() = runComposeUiTest {
        show(BreathState())
        onNodeWithTag(BreathTags.BOX_SECONDS).assertDoesNotExist()
        update(BreathState(pattern = BreathPattern.BOX, typedBoxSeconds = "6"))
        onNodeWithText("In for 6, hold for 6, out for 6, hold for 6").assertExists()
        onNodeWithTag(BreathTags.BOX_SECONDS).performScrollTo().performTextReplacement("8")
        assertEquals(listOf<BreathIntent>(BreathIntent.ChangeBoxSeconds("8")), sent)
    }

    @Test
    fun setup_explainsBoxSecondsThatMakeNoSense() = runComposeUiTest {
        show(BreathState(pattern = BreathPattern.BOX, typedBoxSeconds = "21"))
        onNodeWithText("Enter a number from 2 to 20.").assertExists()
        onNodeWithTag(BreathTags.START).assertIsNotEnabled()
    }

    @Test
    fun omSeconds_areOfferedOnlyWithAnOmChant() = runComposeUiTest {
        show(BreathState())
        onNodeWithTag(BreathTags.OM_SECONDS_PREFIX + "14").assertDoesNotExist()
        update(BreathState(pattern = BreathPattern.OM))
        onNodeWithTag(BreathTags.OM_SECONDS_PREFIX + "14").assertIsSelected()
        onNodeWithTag(BreathTags.OM_SECONDS_PREFIX + "21").performScrollTo().performClick()
        assertEquals(listOf<BreathIntent>(BreathIntent.ChooseOmSeconds(21)), sent)
        update(state.copy(omSeconds = 21))
        onNodeWithText("In for 4, then A for 3, U for 6, M for 12, rest for 4").assertExists()
    }

    @Test
    fun chantBarAndOmSign_showOnlyWhereTheyBelong() = runComposeUiTest {
        show(running)
        onNodeWithTag(BreathTags.CHANT_BAR).assertDoesNotExist()
        listOf(1 to false, 5 to true, 19 to false).forEach { (second, isChant) ->
            update(running.copy(pattern = BreathPattern.OM, elapsed = second.seconds))
            onNodeWithTag(BreathTags.CHANT_BAR).assertExists()
            onNodeWithTag(BreathTags.OM_SIGN).run { if (isChant) assertExists() else assertDoesNotExist() }
        }
    }

    @Test
    fun setup_explainsALengthThatMakesNoSense() = runComposeUiTest {
        setContent { BreathScreen(BreathState(typedMinutes = "90"), {}, {}) }
        onNodeWithText("Enter a number from 0.1 to 60.").assertExists()
        onNodeWithTag(BreathTags.START).assertIsNotEnabled()
    }
}
