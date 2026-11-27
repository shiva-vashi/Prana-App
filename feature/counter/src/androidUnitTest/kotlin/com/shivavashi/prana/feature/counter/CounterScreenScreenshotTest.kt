package com.shivavashi.prana.feature.counter

import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.model.JapaSession
import kotlinx.datetime.LocalDate
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

/**
 * Visual-regression tests (Section 9): capture the counter in light and dark.
 * They double as the accessibility/theming safety net. Baselines are recorded
 * with `recordRoborazziDebug` and checked with `verifyRoborazziDebug`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel5)
class CounterScreenScreenshotTest {

    private val sample = CounterState(
        todayCount = 72,
        dailyTarget = 108,
        totalDays = 21,
        daysCompleted = 5,
        isLoading = false,
        history = listOf(
            JapaSession(LocalDate(2026, 11, 27), 72),
            JapaSession(LocalDate(2026, 11, 26), 108),
        ),
    )

    @Test
    fun counterLight() {
        captureRoboImage("counter_light.png") {
            PranaTheme(darkTheme = false) {
                CounterScreen(state = sample, onIntent = {})
            }
        }
    }

    @Test
    fun counterDark() {
        captureRoboImage("counter_dark.png") {
            PranaTheme(darkTheme = true) {
                CounterScreen(state = sample, onIntent = {})
            }
        }
    }

    @Test
    fun historyLight() {
        captureRoboImage("counter_history_light.png") {
            PranaTheme(darkTheme = false) {
                CounterScreen(state = sample.copy(selectedView = CounterView.HISTORY), onIntent = {})
            }
        }
    }
}
