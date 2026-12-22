package com.shivavashi.prana.feature.lotus

import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.model.LotusGrowth
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

/** Visual baselines of the lotus page. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel5)
class LotusScreenshotsTest {

    @Test
    fun growing() = shot("lotus_growing", LotusGrowth(108L * 108 * 9 + 50 * 108 + 42, goldenFlowers = 2))

    @Test
    fun new() = shot("lotus_new", LotusGrowth(108L * 3, goldenFlowers = 0), dark = true)

    // CI verifies on Linux; its text anti-aliasing differs slightly from other systems.
    private val options =
        RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = CHANGE_THRESHOLD))

    private fun shot(name: String, growth: LotusGrowth, dark: Boolean = false) =
        captureRoboImage("screenshots/$name.png", roborazziOptions = options) {
            PranaTheme(darkTheme = dark) { LotusScreen(growth, {}) }
        }
}

private const val CHANGE_THRESHOLD = 0.001f
