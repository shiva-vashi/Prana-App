package com.shivavashi.prana.feature.counter

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.feature.counter.Fixtures.navaratri
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.insights.GroupInsightsScreen
import com.shivavashi.prana.feature.counter.insights.GroupInsightsState
import com.shivavashi.prana.feature.counter.insights.GroupInsightsViewModel
import com.shivavashi.prana.model.DayTotal
import kotlinx.datetime.LocalDate
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Group insights: the summary, daily chart and share by count, plus the day range. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class GroupInsightsTest {

    private val today = LocalDate(2026, 11, 27)
    private val days = listOf(
        DayTotal(LocalDate(2026, 11, 25), 300),
        DayTotal(LocalDate(2026, 11, 26), 0),
        DayTotal(today, 540),
        DayTotal(LocalDate(2026, 11, 28), 0),
    )

    @Test
    fun screen_showsSummaryStatsAndPace() = runComposeUiTest {
        var back = false
        setContent {
            PranaTheme {
                GroupInsightsScreen(GroupInsightsState(false, navaratri, days, today), onBack = { back = true })
            }
        }
        onNodeWithText("2,700 / 10,000").assertExists()
        onNodeWithText("27% done · 7,300 to go · 23 days left").assertExists()
        onNodeWithText("Today 540 · best 540 · avg 420").assertExists()
        onNodeWithTag(TestTags.INSIGHTS).performScrollToNode(hasText("Share by count"))
        onNodeWithContentDescription("$today: 540").assertExists()
        onNodeWithContentDescription("Back").performClick()
        assertTrue(back)
    }

    @Test
    fun screen_hintsWhenNothingRecorded() = runComposeUiTest {
        val empty = navaratri.copy(counts = emptyList(), done = 0)
        setContent {
            PranaTheme {
                GroupInsightsScreen(GroupInsightsState(false, empty, listOf(DayTotal(today, 0)), today), onBack = {})
            }
        }
        onNodeWithText("Japa you count from today is recorded here, one bar per day.").assertExists()
        onNodeWithTag(TestTags.INSIGHTS).performScrollToNode(hasText("No counts in this group yet."))
    }

    @Test
    fun screen_withoutProgressShowsOnlyTitle() = runComposeUiTest {
        setContent { PranaTheme { GroupInsightsScreen(GroupInsightsState(), onBack = {}) } }
        onNodeWithText("Insights").assertExists()
    }

    @Test
    fun dayRange_fillsGapsFromStartToTargetDate() {
        val range = GroupInsightsViewModel.dayRange(
            recorded = listOf(DayTotal(LocalDate(2026, 11, 26), 50), DayTotal(today, -5)),
            today = today,
            start = LocalDate(2026, 11, 25),
            end = LocalDate(2026, 11, 29),
        )
        assertEquals(LocalDate(2026, 11, 25), range.first().day)
        assertEquals(LocalDate(2026, 11, 29), range.last().day)
        assertEquals(listOf(0, 50, 0, 0, 0), range.map { it.amount })
    }

    @Test
    fun dayRange_capsLongRangesAroundToday() {
        val range = GroupInsightsViewModel.dayRange(
            recorded = emptyList(),
            today = today,
            start = LocalDate(2026, 1, 1),
            end = null,
        )
        // Older days drop off: the range keeps the half-window before today and ends today.
        assertEquals(GroupInsightsViewModel.MAX_DAYS / 2 + 1, range.size)
        assertEquals(LocalDate(2026, 10, 28), range.first().day)
        assertEquals(today, range.last().day)
    }
}
