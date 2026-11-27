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
import com.shivavashi.prana.feature.counter.detail.CounterDialog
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

/** UI behavior for the list and the three counter views. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class CounterScreensTest {

    private val started = Instant.parse("2026-11-03T06:00:00Z")
    private val shiva = JapaCount(1, "Om Namah Shivaya", done = 540, goal = 1080, startedAt = started)
    private val gayatri = JapaCount(2, "Gayatri", done = 324, goal = null, startedAt = started)
    private val over = JapaCount(3, "Hanuman Chalisa", done = 1085, goal = 1080, startedAt = started)
    private val listState = CountListState(counts = listOf(shiva, gayatri, over), isLoading = false)

    private fun counter(count: JapaCount, view: CounterViewMode) =
        CounterState(count = count.copy(view = view), settings = CounterSettings(), isLoading = false)

    @Test
    fun listShowsCountsAndOpensNewCount() = runComposeUiTest {
        val intents = mutableListOf<CountListIntent>()
        setContent { PranaTheme { CountListScreen(listState, { intents += it }, onOpenCount = {}) } }
        onNodeWithText("Om Namah Shivaya").assertExists()
        onNodeWithText("540 / 1,080 · Started 3 Nov 2026").assertExists()
        onNodeWithTag(TestTags.NEW_COUNT).performClick()
        assertEquals(CountListIntent.OpenDialog(ListDialog.NewCount), intents.last())
    }

    @Test
    fun newCountDialogCreates() = runComposeUiTest {
        val intents = mutableListOf<CountListIntent>()
        setContent {
            PranaTheme { CountListScreen(
                listState.copy(dialog = ListDialog.NewCount),
                { intents += it },
                onOpenCount = {},
            ) }
        }
        onNodeWithTag(TestTags.TITLE_FIELD).performTextInput("Arunachala")
        onNodeWithTag(TestTags.GOAL_FIELD).performTextInput("108")
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(CountListIntent.Create("Arunachala", 108), intents.last())
    }

    @Test
    fun bigMinusShowsNegativePastGoal() = runComposeUiTest {
        setContent { PranaTheme { CounterScreen(counter(over, CounterViewMode.BIG_MINUS), {}, onBack = {}) } }
        onNodeWithTag(TestTags.COUNT).assertTextEquals("−5")
        onNodeWithText("✓ Goal reached · 1,085 done").assertExists()
    }

    @Test
    fun bigPlusKeepsCountingPastGoal() = runComposeUiTest {
        val intents = mutableListOf<CounterIntent>()
        setContent { PranaTheme { CounterScreen(
            counter(over, CounterViewMode.BIG_PLUS),
            { intents += it },
            onBack = {},
        ) } }
        onNodeWithText("of 1,080  ✓ +5 over").assertExists()
        onNodeWithTag(TestTags.BIG_BUTTON).performClick()
        assertEquals(CounterIntent.Increment, intents.last())
    }

    @Test
    fun bigMinusWithoutGoalAsksForGoal() = runComposeUiTest {
        val intents = mutableListOf<CounterIntent>()
        setContent { PranaTheme { CounterScreen(
            counter(gayatri, CounterViewMode.BIG_MINUS),
            { intents += it },
            onBack = {},
        ) } }
        onNodeWithTag(TestTags.SET_GOAL).performClick()
        assertEquals(CounterIntent.OpenDialog(CounterDialog.Settings), intents.last())
    }

    @Test
    fun settingsBlocksBigMinusWithoutGoal() = runComposeUiTest {
        val state = counter(gayatri, CounterViewMode.BIG_MINUS).copy(dialog = CounterDialog.Settings)
        setContent { PranaTheme { CounterScreen(state, {}, onBack = {}) } }
        onNodeWithTag(TestTags.GOAL_REQUIRED).assertExists()
        onNodeWithTag(TestTags.CONFIRM).assertIsNotEnabled()
    }

    @Test
    fun classicMinusDisabledAtZero() = runComposeUiTest {
        setContent {
            PranaTheme { CounterScreen(counter(gayatri.copy(done = 0), CounterViewMode.CLASSIC), {}, onBack = {}) }
        }
        onNodeWithTag(TestTags.MINUS).assertIsNotEnabled()
    }
}
