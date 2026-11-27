package com.shivavashi.prana.feature.counter

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.feature.counter.detail.CounterIntent
import com.shivavashi.prana.feature.counter.detail.CounterScreen
import com.shivavashi.prana.feature.counter.detail.CounterState
import com.shivavashi.prana.feature.counter.list.CountListIntent
import com.shivavashi.prana.feature.counter.list.CountListScreen
import com.shivavashi.prana.feature.counter.list.CountListState
import com.shivavashi.prana.feature.counter.list.ListDialog
import com.shivavashi.prana.feature.counter.ui.TestTags
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.JapaCount
import kotlinx.datetime.Instant
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

/** Visual baselines (recordRoborazziDebug / verifyRoborazziDebug) for the list, views and settings. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel5)
class CounterScreenshotsTest {

    private val started = Instant.parse("2026-11-03T06:00:00Z")
    private val shiva = JapaCount(1, "Om Namah Shivaya", done = 540, goal = 1080, startedAt = started)
    private val gayatri = JapaCount(2, "Gayatri", done = 324, goal = null, startedAt = started)
    private val over = JapaCount(3, "Hanuman Chalisa", done = 1085, goal = 1080, startedAt = started)
    private val listState = CountListState(counts = listOf(shiva, gayatri, over), isLoading = false)

    private fun counter(count: JapaCount, view: CounterViewMode) =
        CounterState(count = count.copy(view = view), settings = CounterSettings(), isLoading = false)

    // --- Visual baselines (recordRoborazziDebug / verifyRoborazziDebug) ---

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


    private fun shot(name: String, dark: Boolean = false, content: @androidx.compose.runtime.Composable () -> Unit) {
        captureRoboImage(name) { PranaTheme(darkTheme = dark) { content() } }
    }
}
