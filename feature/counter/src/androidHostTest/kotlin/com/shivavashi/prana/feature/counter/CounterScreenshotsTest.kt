package com.shivavashi.prana.feature.counter

import androidx.compose.ui.test.ExperimentalTestApi
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.domain.usecase.CountListOverview
import com.shivavashi.prana.feature.counter.detail.CounterScreen
import com.shivavashi.prana.feature.counter.detail.CounterState
import com.shivavashi.prana.feature.counter.list.CountListScreen
import com.shivavashi.prana.feature.counter.list.CountListState
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.GroupProgress
import kotlinx.datetime.LocalDate
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.time.Instant

/**
 * Visual baselines (recordRoborazziAndroidHostTest / verifyRoborazziAndroidHostTest)
 * for the list, views and settings.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel5)
class CounterScreenshotsTest {

    private val started = Instant.parse("2026-11-03T06:00:00Z")
    private val shiva = Count(1, "Om Namah Shivaya", done = 540, goal = 1080, startedAt = started)
    private val gayatri = Count(2, "Gayatri", done = 324, goal = null, startedAt = started)
    private val over = Count(3, "Hanuman Chalisa", done = 1085, goal = 1080, startedAt = started)
    private val navaratri = GroupProgress(
        group = CountGroup(1, "Navaratri Sadhana", "For family well-being", 10_000, LocalDate(2026, 12, 20), started),
        counts = listOf(shiva, over),
        done = 2_700,
        daysLeft = 23,
    )
    private val yearly = GroupProgress(
        group = CountGroup(2, "Yearly 1 Lakh", null, 100_000, null, started),
        counts = listOf(shiva),
        done = 12_450,
        daysLeft = null,
    )
    private val listState = CountListState(
        overview = CountListOverview(
            groups = listOf(navaratri, yearly),
            ungrouped = listOf(gayatri),
            completed = emptyList(),
            all = listOf(shiva, gayatri, over),
        ),
        isLoading = false,
    )

    private fun counter(count: Count, view: CounterViewMode) =
        CounterState(count = count.copy(view = view), settings = CounterSettings(), isLoading = false)

    // --- Visual baselines (recordRoborazziAndroidHostTest / verifyRoborazziAndroidHostTest) ---

    @Test
    fun screenshotList() = shot("screenshots/counts_list_light.png", dark = false) {
        CountListScreen(listState, {}, onOpenCount = {})
    }

    @Test
    fun screenshotListDark() = shot("screenshots/counts_list_dark.png", dark = true) {
        CountListScreen(listState, {}, onOpenCount = {})
    }

    @Test
    fun screenshotBigPlus() = shot("screenshots/counter_big_plus.png") {
        CounterScreen(counter(shiva, CounterViewMode.BIG_PLUS), {}, onBack = {})
    }

    @Test
    fun screenshotBigMinus() = shot("screenshots/counter_big_minus.png") {
        CounterScreen(counter(shiva, CounterViewMode.BIG_MINUS), {}, onBack = {})
    }

    @Test
    fun screenshotClassic() = shot("screenshots/counter_classic.png") {
        CounterScreen(counter(shiva, CounterViewMode.CLASSIC), {}, onBack = {})
    }

    @Test
    fun screenshotEyesClosed() = shot("screenshots/counter_eyes_closed.png") {
        CounterScreen(counter(shiva, CounterViewMode.BIG_PLUS).copy(isEyesClosed = true), {}, onBack = {})
    }

    // Text anti-aliasing differs between Linux (CI), Windows and macOS by about
    // 0.01% of pixels. Allow 0.1% so a baseline from any OS verifies on any
    // other, while a real UI change (colours, layout, text) still fails.
    private val options = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(changeThreshold = CHANGE_THRESHOLD),
    )

    private fun shot(name: String, dark: Boolean = false, content: @androidx.compose.runtime.Composable () -> Unit) {
        captureRoboImage(name, roborazziOptions = options) { PranaTheme(darkTheme = dark) { content() } }
    }
}

private const val CHANGE_THRESHOLD = 0.001f
