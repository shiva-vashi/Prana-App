package com.shivavashi.prana.feature.counter

import android.app.Application
import android.content.Context
import android.os.VibratorManager
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalSoundEffect
import androidx.compose.ui.platform.SoundEffect
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.feature.counter.common.AppTapFeedback
import com.shivavashi.prana.feature.counter.common.CounterTapControls
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * App-wide tap feedback: buttons follow the global Click sound and Haptics
 * settings, while counter tap controls mute it (they use the count's own).
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class TapSoundTest {

    private class CountingSound : SoundEffect {
        var clicks = 0
        override fun playClickSound() {
            clicks++
        }
    }

    @Test
    fun counterControlsMuteSystemClick_otherButtonsKeepIt() = runComposeUiTest {
        val system = CountingSound()
        setContent {
            CompositionLocalProvider(LocalSoundEffect provides system) {
                Column {
                    Button(onClick = {}) { Text("Settings") }
                    CounterTapControls { Button(onClick = {}) { Text("Add one") } }
                }
            }
        }

        onNodeWithText("Add one").performClick()
        waitForIdle()
        assertEquals(0, system.clicks)

        onNodeWithText("Settings").performClick()
        waitForIdle()
        assertEquals(1, system.clicks)
    }

    private fun vibrator() = (
        RuntimeEnvironment.getApplication()
            .getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        ).defaultVibrator

    private fun buzzedAfterTap(haptics: Boolean, onCounter: Boolean): Boolean {
        var buzzed = false
        runComposeUiTest {
            setContent {
                AppTapFeedback(sound = false, haptics = haptics) {
                    if (onCounter) {
                        CounterTapControls { Button(onClick = {}) { Text("Tap") } }
                    } else {
                        Button(onClick = {}) { Text("Tap") }
                    }
                }
            }
            onNodeWithText("Tap").performClick()
            waitForIdle()
            buzzed = shadowOf(vibrator()).vibrationAttributesFromLastVibration != null
        }
        return buzzed
    }

    @Test
    fun globalHapticsOn_anyButtonVibrates() = assertTrue(buzzedAfterTap(haptics = true, onCounter = false))

    @Test
    fun globalHapticsOff_buttonsStayStill() = assertFalse(buzzedAfterTap(haptics = false, onCounter = false))

    @Test
    fun counterControls_ignoreGlobalFeedback() = assertFalse(buzzedAfterTap(haptics = true, onCounter = true))
}
