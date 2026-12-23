package com.shivavashi.prana.feature.counter

import android.app.Application
import android.content.Context
import android.os.VibrationEffect
import android.os.VibratorManager
import android.view.KeyEvent
import android.view.View
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.feature.counter.Fixtures.gayatri
import com.shivavashi.prana.feature.counter.Fixtures.navaratriGroup
import com.shivavashi.prana.feature.counter.Fixtures.started
import com.shivavashi.prana.feature.counter.common.LocalVolumeKeys
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.common.UiError
import com.shivavashi.prana.feature.counter.common.VolumeKeys
import com.shivavashi.prana.feature.counter.detail.CounterIntent
import com.shivavashi.prana.feature.counter.detail.CounterScreen
import com.shivavashi.prana.feature.counter.detail.CounterState
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.GroupProgress
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The dark full-screen mode: its gestures, vibrations and screen reader actions. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class EyesClosedCounterTest {

    private val volumeKeys = VolumeKeys()
    private val intents = mutableListOf<CounterIntent>()
    private val normal = CounterState(
        count = gayatri,
        settings = CounterSettings(sound = false, haptics = false, volumeKeys = true),
        isLoading = false,
    )
    private val open = normal.copy(isEyesClosed = true)
    private val buzzing = open.copy(settings = CounterSettings(sound = false, haptics = true))
    private var state by mutableStateOf(open)
    private lateinit var view: View
    private var backs = 0
    private var pressBack: () -> Unit = {}

    private fun ComposeUiTest.show(initial: CounterState) {
        state = initial
        setContent {
            view = LocalView.current
            val dispatcher = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            pressBack = dispatcher::onBackPressed
            CompositionLocalProvider(LocalVolumeKeys provides volumeKeys) {
                PranaTheme { CounterScreen(state, { intents += it }, onBack = { backs++ }) }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.update(next: CounterState) {
        state = next
        waitForIdle()
    }

    private fun ComposeUiTest.touch(block: TouchInjectionScope.() -> Unit) {
        onNodeWithTag(TestTags.EYES_CLOSED).performTouchInput(block)
        waitForIdle()
    }

    private fun TouchInjectionScope.drag(x: Float = 0f, y: Float = 0f) =
        swipe(center, center + Offset(x.dp.toPx(), y.dp.toPx()))

    private fun counted(count: Count) = GroupProgress(
        group = navaratriGroup.copy(target = 325),
        counts = listOf(count),
        done = count.done,
        daysLeft = null,
    )

    private val vibrator = (
        RuntimeEnvironment.getApplication()
            .getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        ).defaultVibrator

    private fun lastPulseMs() = shadowOf(vibrator).milliseconds

    /** A pattern the app never plays, to tell whether it vibrates after this. */
    private fun vibrateMarker() = vibrator.vibrate(VibrationEffect.createWaveform(MARKER, -1))

    private fun isMarkerLast() = shadowOf(vibrator).pattern.contentEquals(MARKER)

    private fun hasVibrated() = shadowOf(vibrator).vibrationAttributesFromLastVibration != null

    // --- Opening ---

    @Test
    fun button_opensTheMode() = runComposeUiTest {
        show(normal)
        onNodeWithTag(TestTags.EYES_CLOSED).assertDoesNotExist()
        onNodeWithTag(TestTags.EYES_CLOSED_OPEN).performClick()
        assertEquals(listOf<CounterIntent>(CounterIntent.OpenEyesClosed), intents)
        update(open)
        onNodeWithTag(TestTags.EYES_CLOSED).assertExists()
        onNodeWithTag(TestTags.BIG_BUTTON).assertDoesNotExist()
    }

    @Test
    fun button_isHiddenWhenTheCountCannotBeCounted() = runComposeUiTest {
        show(normal)
        onNodeWithTag(TestTags.EYES_CLOSED_OPEN).assertExists()
        listOf(
            gayatri.copy(goal = 324, completedAt = started),
            gayatri.copy(view = CounterViewMode.BIG_MINUS),
        ).forEach {
            update(normal.copy(count = it))
            onNodeWithTag(TestTags.EYES_CLOSED_OPEN).assertDoesNotExist()
        }
    }

    @Test
    fun hint_showsOnEntryAndThenGoesAway() = runComposeUiTest {
        mainClock.autoAdvance = false
        show(open)
        onNodeWithTag(TestTags.EYES_CLOSED_HINT).assertExists()
        mainClock.advanceTimeBy(HINT_GONE_MS)
        onNodeWithTag(TestTags.EYES_CLOSED_HINT).assertDoesNotExist()
        onNodeWithTag(TestTags.EYES_CLOSED).assertExists()
    }

    // --- Gestures ---

    @Test
    fun tapAnywhere_addsOne() = runComposeUiTest {
        show(open)
        touch { click(center) }
        touch { click(topLeft + Offset(1f, 1f)) }
        touch { click(bottomRight - Offset(1f, 1f)) }
        assertEquals(List<CounterIntent>(3) { CounterIntent.Increment }, intents)
    }

    @Test
    fun tapThatSlipsALittle_stillAddsOne() = runComposeUiTest {
        show(open)
        touch { drag(x = -20f) }
        assertEquals(listOf<CounterIntent>(CounterIntent.Increment), intents)
    }

    @Test
    fun swipeLeft_undoesOne() = runComposeUiTest {
        show(open)
        touch { drag(x = -120f) }
        assertEquals(listOf<CounterIntent>(CounterIntent.Decrement), intents)
    }

    @Test
    fun swipeLeftAtZero_doesNothing() = runComposeUiTest {
        show(buzzing.copy(count = gayatri.copy(done = 0)))
        touch { drag(x = -120f) }
        assertTrue(intents.isEmpty())
        assertFalse(hasVibrated())
    }

    @Test
    fun otherSwipes_doNothing() = runComposeUiTest {
        show(open)
        touch { drag(x = 120f) }
        touch { drag(y = 120f) }
        touch { drag(y = -120f) }
        touch { drag(x = -40f) } // neither a tap nor a swipe
        touch { drag(x = -80f, y = 120f) } // mostly down
        assertTrue(intents.isEmpty())
    }

    @Test
    fun touchTakenOverByTheSystem_doesNothing() = runComposeUiTest {
        show(open)
        touch {
            down(center)
            cancel()
        }
        assertTrue(intents.isEmpty())
    }

    @Test
    fun pressAndHold_leavesWithoutCounting() = runComposeUiTest {
        show(open)
        touch { longClick(durationMillis = 1_000) }
        assertEquals(listOf<CounterIntent>(CounterIntent.CloseEyesClosed), intents)
    }

    @Test
    fun slowTap_countsAndDoesNotLeave() = runComposeUiTest {
        show(open)
        touch { longClick(durationMillis = 600) }
        assertEquals(listOf<CounterIntent>(CounterIntent.Increment), intents)
    }

    @Test
    fun systemBack_leavesTheModeButNotTheCounter() = runComposeUiTest {
        show(open)
        runOnIdle { pressBack() }
        waitForIdle()
        assertEquals(listOf<CounterIntent>(CounterIntent.CloseEyesClosed), intents)
        assertEquals(0, backs)
    }

    // --- Counting aids ---

    @Test
    fun volumeKeysAndScreenOn_keepWorking() = runComposeUiTest {
        show(open)
        assertTrue(view.keepScreenOn)
        listOf(KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN).forEach {
            assertTrue(volumeKeys.onKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, it)))
            assertTrue(volumeKeys.onKeyEvent(KeyEvent(KeyEvent.ACTION_UP, it)))
        }
        assertEquals(listOf<CounterIntent>(CounterIntent.Increment, CounterIntent.Decrement), intents)
    }

    @Test
    fun storageError_isShown() = runComposeUiTest {
        mainClock.autoAdvance = false
        show(open.copy(error = UiError.Storage))
        mainClock.advanceTimeBy(500)
        onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss)).assertExists()
    }

    // --- Vibrations ---

    @Test
    fun tap_usesTheCountsOwnHaptics() = runComposeUiTest {
        show(open.copy(count = gayatri.copy(haptics = true)))
        assertFalse(hasVibrated())
        touch { click() }
        assertTrue(hasVibrated())
    }

    @Test
    fun quarterPulse_isFeltOnlyWithEyesClosedAndHapticsOn() = runComposeUiTest {
        show(buzzing.copy(isEyesClosed = false))
        update(state.copy(quarterPulses = 1)) // on the normal counter
        update(state.copy(isEyesClosed = true)) // entering doesn't replay it
        update(open.copy(quarterPulses = 2)) // haptics off
        assertEquals(0, lastPulseMs())
        update(buzzing.copy(quarterPulses = 3))
        assertEquals(QUARTER_MS, lastPulseMs())
    }

    @Test
    fun malaPulse_isFeltAcrossEnteringAndLeaving() = runComposeUiTest {
        show(buzzing.copy(isEyesClosed = false, malaPulses = 1))
        update(buzzing.copy(malaPulses = 1))
        assertEquals(0, lastPulseMs())
        update(buzzing.copy(malaPulses = 2))
        assertEquals(MALA_MS, lastPulseMs())
    }

    @Test
    fun goalAndGroupOnTheSameTap_vibrateOnceWhicheverComesFirst() {
        val before = gayatri.copy(goal = 325)
        val after = before.copy(done = 325)
        val start = buzzing.copy(count = before, groups = listOf(counted(before)))
        val both = start.copy(count = after, groups = listOf(counted(after)))
        listOf(start.copy(count = after), start.copy(groups = listOf(counted(after)))).forEach { first ->
            runComposeUiTest {
                show(start)
                vibrateMarker()
                update(first)
                assertFalse(isMarkerLast(), "nothing vibrated first")
                vibrateMarker()
                update(both)
                assertTrue(isMarkerLast(), "vibrated twice")
            }
        }
    }

    @Test
    fun goalOrGroupReachedWhileThePageWasClosed_staysStill() = runComposeUiTest {
        val before = gayatri.copy(goal = 325)
        val after = before.copy(done = 325)
        show(buzzing.copy(count = before, groups = listOf(counted(before)), visits = 1))
        vibrateMarker()
        update(buzzing.copy(count = after, groups = listOf(counted(after)), visits = 2))
        assertTrue(isMarkerLast())
    }

    @Test
    fun goalReachedAgainAfterAnUndo_vibratesAgain() = runComposeUiTest {
        val before = gayatri.copy(goal = 325)
        val reached = buzzing.copy(count = before.copy(done = 325))
        show(buzzing.copy(count = before))
        update(reached)
        update(buzzing.copy(count = before))
        vibrateMarker()
        update(reached)
        assertFalse(isMarkerLast())
    }

    // --- Screen readers ---

    @Test
    fun screenReader_hearsTheTotalOrWhatIsLeft() = runComposeUiTest {
        show(open)
        onNodeWithTag(TestTags.EYES_CLOSED)
            .assertContentDescriptionEquals("Counting with eyes closed. 324 done.")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
        update(open.copy(count = gayatri.copy(goal = 400, view = CounterViewMode.BIG_MINUS)))
        onNodeWithTag(TestTags.EYES_CLOSED).assertContentDescriptionEquals("Counting with eyes closed. 76 left.")
    }

    @Test
    fun screenReaderActions_addUndoAndLeave() = runComposeUiTest {
        show(open)
        val node = onNodeWithTag(TestTags.EYES_CLOSED)
        node.performSemanticsAction(SemanticsActions.OnClick)
        node.performSemanticsAction(SemanticsActions.OnLongClick)
        val config = node.fetchSemanticsNode().config
        assertEquals("Add one", config[SemanticsActions.OnClick].label)
        val actions = config.getOrNull(SemanticsActions.CustomActions).orEmpty()
        assertEquals(listOf("Undo one", "Leave eyes-closed counting"), actions.map { it.label })
        runOnIdle { actions.forEach { assertTrue(it.action()) } }
        assertEquals(
            listOf(
                CounterIntent.Increment,
                CounterIntent.CloseEyesClosed,
                CounterIntent.Decrement,
                CounterIntent.CloseEyesClosed,
            ),
            intents,
        )
    }
}

private const val QUARTER_MS = 70L
private const val MALA_MS = 150L
private val MARKER = longArrayOf(0, 5)
private const val HINT_GONE_MS = 7_000L
