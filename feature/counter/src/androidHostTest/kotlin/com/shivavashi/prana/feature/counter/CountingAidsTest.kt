package com.shivavashi.prana.feature.counter

import android.app.Application
import android.content.Context
import android.os.VibratorManager
import android.view.KeyEvent
import android.view.View
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.feature.counter.Fixtures.gayatri
import com.shivavashi.prana.feature.counter.Fixtures.started
import com.shivavashi.prana.feature.counter.common.GlobalSettingsDialog
import com.shivavashi.prana.feature.counter.common.LocalVolumeKeys
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.common.VolumeKeys
import com.shivavashi.prana.feature.counter.detail.CounterDialog
import com.shivavashi.prana.feature.counter.detail.CounterIntent
import com.shivavashi.prana.feature.counter.detail.CounterScreen
import com.shivavashi.prana.feature.counter.detail.CounterState
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What makes long counting easier: malas, the screen staying on and the volume keys. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class CountingAidsTest {

    private val up = KeyEvent.KEYCODE_VOLUME_UP
    private val down = KeyEvent.KEYCODE_VOLUME_DOWN
    private val volumeKeys = VolumeKeys()
    private val intents = mutableListOf<CounterIntent>()
    private val counting = CounterState(
        count = gayatri,
        settings = CounterSettings(sound = false, haptics = false, volumeKeys = true),
        isLoading = false,
    )
    private val locked = counting.copy(count = gayatri.copy(goal = 324, completedAt = started))
    private var state by mutableStateOf(counting)
    private var isOpen by mutableStateOf(true)
    private lateinit var view: View

    private fun ComposeUiTest.show(initial: CounterState) {
        state = initial
        setContent {
            view = LocalView.current
            CompositionLocalProvider(LocalVolumeKeys provides volumeKeys) {
                PranaTheme { if (isOpen) CounterScreen(state, { intents += it }, onBack = {}) }
            }
        }
        waitForIdle()
    }

    private fun press(key: Int, repeat: Int = 0) =
        volumeKeys.onKeyEvent(KeyEvent(0, 0, KeyEvent.ACTION_DOWN, key, repeat))

    private fun release(key: Int) = volumeKeys.onKeyEvent(KeyEvent(KeyEvent.ACTION_UP, key))

    /** Whether a whole press and release was used by the counter; both halves must agree. */
    private fun tap(key: Int): Boolean {
        val used = press(key)
        assertEquals(used, release(key))
        return used
    }

    private fun vibrator() = shadowOf(
        (RuntimeEnvironment.getApplication().getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager)
            .defaultVibrator,
    )

    @Test
    fun malas_areShownWithTheBeadsOfTheCurrentOne() = runComposeUiTest {
        show(counting)
        mapOf(
            0 to "0 malas · 0 / 108",
            107 to "0 malas · 107 / 108",
            108 to "1 mala · 0 / 108",
            109 to "1 mala · 1 / 108",
            366 to "3 malas · 42 / 108",
        ).forEach { (done, text) ->
            state = counting.copy(count = gayatri.copy(done = done))
            waitForIdle()
            onNodeWithTag(TestTags.MALAS).assertTextEquals(text)
        }
    }

    @Test
    fun malaPulse_vibratesOnlyWhenItGrowsAndHapticsAreOn() = runComposeUiTest {
        val buzzing = counting.copy(settings = CounterSettings(sound = false, haptics = true), malaPulses = 1)
        show(buzzing)
        assertEquals(0, vibrator().milliseconds) // opening the screen

        state = buzzing.copy(malaPulses = 2)
        waitForIdle()
        assertEquals(MALA_MS, vibrator().milliseconds)
    }

    @Test
    fun malaPulse_staysStillWithHapticsOff() = runComposeUiTest {
        show(counting)
        state = counting.copy(malaPulses = 1)
        waitForIdle()
        assertEquals(0, vibrator().milliseconds)
    }

    @Test
    fun volumeKeys_countUpAndUndo() = runComposeUiTest {
        show(counting)
        assertTrue(tap(up))
        assertTrue(tap(down))
        assertEquals(listOf<CounterIntent>(CounterIntent.Increment, CounterIntent.Decrement), intents)
    }

    @Test
    fun volumeKeys_useTheCountsOwnHaptics() = runComposeUiTest {
        show(counting.copy(count = gayatri.copy(haptics = true)))
        assertEquals(null, vibrator().vibrationAttributesFromLastVibration)
        tap(up)
        assertTrue(vibrator().vibrationAttributesFromLastVibration != null)
    }

    @Test
    fun heldVolumeKey_countsOnceAndNeverChangesTheVolume() = runComposeUiTest {
        show(counting)
        assertTrue(press(up))
        assertTrue(press(up, repeat = 1))
        assertTrue(press(up, repeat = 2))
        assertTrue(release(up))
        assertEquals(listOf<CounterIntent>(CounterIntent.Increment), intents)
    }

    @Test
    fun volumeDownAtZero_doesNothingButIsStillUsed() = runComposeUiTest {
        show(counting.copy(count = gayatri.copy(done = 0)))
        assertTrue(tap(down))
        assertTrue(intents.isEmpty())
    }

    @Test
    fun volumeKeys_changeTheVolumeWhenTheCounterCannotUseThem() = runComposeUiTest {
        show(counting)
        listOf(
            counting.copy(settings = CounterSettings()),
            counting.copy(dialog = CounterDialog.EditCount),
            counting.copy(count = gayatri.copy(view = CounterViewMode.BIG_MINUS)), // needs a goal
            locked,
        ).forEach {
            state = it
            waitForIdle()
            assertFalse(tap(up), "used by $it")
            assertFalse(tap(down), "used by $it")
        }
        assertTrue(intents.isEmpty())
    }

    @Test
    fun volumeKeys_areReleasedOnLeavingTheScreen() = runComposeUiTest {
        show(counting)
        isOpen = false
        waitForIdle()
        assertFalse(tap(up))
        assertTrue(intents.isEmpty())
    }

    @Test
    fun keyHeldWhileADialogOpens_isStillUsedUntilReleased() = runComposeUiTest {
        show(counting)
        assertTrue(press(up))
        state = counting.copy(dialog = CounterDialog.EditCount)
        waitForIdle()
        assertTrue(press(up, repeat = 1))
        assertTrue(release(up))
        assertFalse(tap(up))
    }

    @Test
    fun otherKeys_areLeftAlone() = runComposeUiTest {
        show(counting)
        assertFalse(tap(KeyEvent.KEYCODE_BACK))
    }

    @Test
    fun screenStaysOn_whileAnUnlockedCountIsOpen() = runComposeUiTest {
        show(counting)
        assertTrue(view.keepScreenOn)
        state = locked
        waitForIdle()
        assertFalse(view.keepScreenOn)
        state = counting
        waitForIdle()
        assertTrue(view.keepScreenOn)
        isOpen = false
        waitForIdle()
        assertFalse(view.keepScreenOn)
    }

    @Test
    fun screenMayTurnOff_whenTheSettingIsOff() = runComposeUiTest {
        show(counting.copy(settings = CounterSettings(keepScreenOn = false)))
        assertFalse(view.keepScreenOn)
    }

    @Test
    fun volumeKeysSetting_isHiddenWhereItIsNotSupported() = runComposeUiTest {
        setContent {
            PranaTheme { GlobalSettingsDialog(CounterSettings(), onSave = {}, onDismiss = {}, showVolumeKeys = false) }
        }
        onNodeWithTag(TestTags.KEEP_SCREEN_ON_SWITCH).assertExists()
        onNodeWithTag(TestTags.VOLUME_KEYS_SWITCH).assertDoesNotExist()
    }
}

private const val MALA_MS = 150L
