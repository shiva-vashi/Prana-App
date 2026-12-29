package com.shivavashi.prana.feature.counter

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.domain.usecase.ObserveGroupInsightsUseCase
import com.shivavashi.prana.domain.usecase.ObserveGroupProgressUseCase
import com.shivavashi.prana.feature.counter.Fixtures.navaratri
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.insights.DayColumn
import com.shivavashi.prana.feature.counter.insights.GroupInsightsScreen
import com.shivavashi.prana.feature.counter.insights.GroupInsightsState
import com.shivavashi.prana.feature.counter.insights.GroupInsightsViewModel
import com.shivavashi.prana.feature.counter.insights.MAX_DAYS
import com.shivavashi.prana.feature.counter.insights.compact
import com.shivavashi.prana.feature.counter.insights.dayRange
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.testing.FakeClock
import com.shivavashi.prana.testing.FakeCountsRepository
import com.shivavashi.prana.testing.FakeGroupsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Group insights: the summary, daily chart and share by count, plus the day range. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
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
    fun screen_showsExactPercentages() = runComposeUiTest {
        // As Floats, 53 and 59 of 100 come out as 52% and 58%.
        val group = navaratri.group.copy(target = 100)
        val counts = listOf(Fixtures.shiva.copy(done = 53), Fixtures.over.copy(done = 47))
        var progress by mutableStateOf(navaratri.copy(group = group, counts = counts, done = 100))
        setContent {
            PranaTheme { GroupInsightsScreen(GroupInsightsState(false, progress, days, today), onBack = {}) }
        }
        onNodeWithText("100% done", substring = true).assertExists()
        onNodeWithTag(TestTags.INSIGHTS).performScrollToNode(hasText("Share by count"))
        onNodeWithText("53%", substring = true).assertExists()
        onNodeWithText("47%", substring = true).assertExists()

        progress = navaratri.copy(group = group, counts = counts, done = 59)
        onNodeWithTag(TestTags.INSIGHTS).performScrollToNode(hasText("59% done", substring = true))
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

    /** The chart of [day] as it is drawn, with a line at [pace]. */
    private fun drawDay(day: DayTotal, pace: Int?, isFuture: Boolean = false): Bitmap {
        var bitmap: Bitmap? = null
        runComposeUiTest {
            setContent {
                PranaTheme { DayColumn(40.dp, day, max = 600, pace, isToday = false, isFuture, showMonth = false) }
            }
            val root = onNodeWithContentDescription("${day.day}: ${day.amount}").fetchSemanticsNode().root
            bitmap = runOnIdle {
                val view = (root as ViewRootForTest).view
                Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
            }
        }
        return checkNotNull(bitmap)
    }

    @Test
    fun aDay_hasALineForThePace() {
        // Both are below the pace and have the same label, so only the line tells them apart.
        val day = days.first()
        assertFalse(drawDay(day, pace = null).sameAs(drawDay(day, pace = 450)))
    }

    @Test
    fun anEmptyDay_isMarkedOnlyOnceItHasCome() {
        val empty = DayTotal(today, 0)
        assertFalse(drawDay(empty, pace = null).sameAs(drawDay(empty, pace = null, isFuture = true)))
    }

    @Test
    fun largeAmounts_areShortened() =
        assertEquals(listOf("999", "1.2k", "1.0m", "2.5m"), listOf(999, 1_234, 1_000_000, 2_599_999).map(::compact))

    @Test
    fun viewModel_startsOnTheDayTheGroupWasMadeWhereThePhoneIs() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val counts = FakeCountsRepository()
            val groups = FakeGroupsRepository(counts, now = Instant.parse("2026-11-24T22:00:00Z"))
            groups.create(GroupInput("Navaratri", null, 1_000, null, emptySet()))
            val currentDay = CurrentDay(FakeClock(today)) { TimeZone.UTC }
            val observe = ObserveGroupInsightsUseCase(ObserveGroupProgressUseCase(counts, groups, currentDay), groups)
            suspend fun firstDay(zone: TimeZone) =
                GroupInsightsViewModel(1, observe, currentDay) { zone }.state.first { !it.isLoading }.days.first().day

            assertEquals(LocalDate(2026, 11, 24), firstDay(TimeZone.UTC))
            assertEquals(LocalDate(2026, 11, 25), firstDay(UtcOffset(hours = 5, minutes = 30).asTimeZone()))
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun dayRange_fillsGapsFromStartToTargetDate() {
        val range = dayRange(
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
        val range = dayRange(
            recorded = emptyList(),
            today = today,
            start = LocalDate(2026, 1, 1),
            end = null,
        )
        // Older days drop off, and nothing lies ahead: all of the days are before today.
        assertEquals(MAX_DAYS, range.size)
        assertEquals(today, range.last().day)
    }

    @Test
    fun dayRange_nearItsEnd_fillsUpWithDaysBeforeToday() {
        val end = LocalDate(2026, 12, 6)
        val range = dayRange(recorded = emptyList(), today = today, start = LocalDate(2026, 1, 1), end = end)
        assertEquals(MAX_DAYS, range.size)
        assertEquals(end, range.last().day)
    }
}
