package com.shivavashi.prana.feature.breath

import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.shivavashi.prana.designsystem.theme.PranaTheme
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

/** Visual baselines of the breath timer. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel5)
class BreathScreenshotsTest {

    @Test
    fun setup() = shot("breath_setup", BreathState())

    @Test
    fun boxSetup() = shot("breath_setup_box", BreathState(pattern = BreathPattern.BOX, typedBoxSeconds = "6"))

    @Test
    fun omSetup() = shot("breath_setup_om", BreathState(pattern = BreathPattern.OM))

    @Test
    fun running() = shot("breath_running", BreathState(status = BreathStatus.RUNNING, elapsed = 3.seconds), dark = true)

    @Test
    fun chanting() = shot("breath_chanting", om(elapsed = 8))

    @Test
    fun resting() = shot("breath_resting", om(elapsed = 19), dark = true)

    private fun om(elapsed: Int) =
        BreathState(pattern = BreathPattern.OM, status = BreathStatus.RUNNING, elapsed = elapsed.seconds)

    // CI verifies on Linux; its text anti-aliasing differs slightly from other systems.
    private val options =
        RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = CHANGE_THRESHOLD))

    private fun shot(name: String, state: BreathState, dark: Boolean = false) =
        captureRoboImage("screenshots/$name.png", roborazziOptions = options) {
            PranaTheme(darkTheme = dark) { BreathScreen(state, {}, {}) }
        }
}

private const val CHANGE_THRESHOLD = 0.001f
