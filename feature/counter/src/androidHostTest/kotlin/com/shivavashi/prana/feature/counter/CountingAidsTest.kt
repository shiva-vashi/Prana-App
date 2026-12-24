package com.shivavashi.prana.feature.counter

import android.app.Application
import android.content.Context
import android.os.VibratorManager
import android.view.View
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
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.detail.CounterScreen
import com.shivavashi.prana.feature.counter.detail.CounterState
import com.shivavashi.prana.model.CounterSettings
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What makes long counting easier: malas and the screen staying on. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class CountingAidsTest {

    private val counting = CounterState(
        count = gayatri,
        settings = CounterSettings(sound = false, haptics = false),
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
            PranaTheme { if (isOpen) CounterScreen(state, onIntent = {}, onBack = {}) }
        }
        waitForIdle()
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
}

private const val MALA_MS = 150L
