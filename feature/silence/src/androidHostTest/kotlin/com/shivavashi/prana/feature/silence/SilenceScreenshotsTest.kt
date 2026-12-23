package com.shivavashi.prana.feature.silence

import androidx.compose.runtime.Composable
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.domain.usecase.SilenceRange
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

/** Visual baselines of the silence pages. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel5)
class SilenceScreenshotsTest {

    @Test
    fun setup() = shot("silence_setup") { Page(SilenceState(SilenceStatus.SETUP, isExact = false)) }

    @Test
    fun running() = shot("silence_running") {
        val session = ENDED.copy(actualSeconds = null, taps = listOf(20, 95, 300))
        Page(SilenceState(SilenceStatus.RUNNING, session = session, remaining = 245.seconds))
    }

    @Test
    fun ringing() = shot("silence_ringing") { Page(SilenceState(SilenceStatus.RINGING)) }

    @Test
    fun form() = shot("silence_form") {
        Page(SilenceState(SilenceStatus.FORM), SilenceFormState(ENDED, SilenceForm("9", "5", "Windy outside")))
    }

    @Test
    fun beads() = shot("silence_form_beads_dark", dark = true) {
        val session = ENDED.copy(taps = listOf(20, 95, 97, 99, 101, 240, 300, 303, 520))
        Page(SilenceState(SilenceStatus.FORM), SilenceFormState(session, SilenceForm("9")))
    }

    @Test
    fun year() = shot("silence_insights_year") { SilenceInsightsScreen(insights(), {}, {}) }

    @Test
    fun month() = shot("silence_insights_month_dark", dark = true) {
        SilenceInsightsScreen(insights(range = SilenceRange.MONTH), {}, {})
    }

    @Composable
    private fun Page(state: SilenceState, form: SilenceFormState = SilenceFormState()) =
        SilenceScreen(state, {}, SilenceActions({}, {}, {}, {}), form)

    // CI verifies on Linux; its text anti-aliasing differs slightly from other systems.
    private val options =
        RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = CHANGE_THRESHOLD))

    private fun shot(name: String, dark: Boolean = false, content: @Composable () -> Unit) =
        captureRoboImage("screenshots/$name.png", roborazziOptions = options) {
            PranaTheme(darkTheme = dark) { content() }
        }
}

private const val CHANGE_THRESHOLD = 0.001f
