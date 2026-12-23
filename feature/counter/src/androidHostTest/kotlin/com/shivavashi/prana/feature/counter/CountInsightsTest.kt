package com.shivavashi.prana.feature.counter

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.domain.usecase.CountStats
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.domain.usecase.ObserveCountInsightsUseCase
import com.shivavashi.prana.feature.counter.Fixtures.finished
import com.shivavashi.prana.feature.counter.Fixtures.gayatri
import com.shivavashi.prana.feature.counter.Fixtures.listState
import com.shivavashi.prana.feature.counter.Fixtures.over
import com.shivavashi.prana.feature.counter.Fixtures.shiva
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.detail.CounterScreen
import com.shivavashi.prana.feature.counter.detail.CounterState
import com.shivavashi.prana.feature.counter.insights.CountInsightsScreen
import com.shivavashi.prana.feature.counter.insights.CountInsightsState
import com.shivavashi.prana.feature.counter.insights.CountInsightsViewModel
import com.shivavashi.prana.feature.counter.list.CountListIntent
import com.shivavashi.prana.feature.counter.list.CountListScreen
import com.shivavashi.prana.feature.counter.list.OpenInsights
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.testing.FakeClock
import com.shivavashi.prana.testing.FakeCountsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days

/** A count's insights: the screen, its ViewModel and the two ways in. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class CountInsightsTest {

    private val today = LocalDate(2026, 11, 27)
    private val clock = FakeClock(today)
    private val currentDay = CurrentDay(clock) { TimeZone.UTC }
    private val stats = CountStats(
        today = 108,
        currentStreak = 1,
        longestStreak = 5,
        bestDay = DayTotal(LocalDate(2026, 11, 20), 1_200),
        activeAverage = 300,
        since = LocalDate(2026, 11, 20),
    )

    private fun state(count: Count, stats: CountStats = this.stats) =
        CountInsightsState(false, count, stats, listOf(DayTotal(today, stats.today)), today)

    @Test
    fun screen_showsTotalsStreaksAndChart() = runComposeUiTest {
        var back = false
        setContent { PranaTheme { CountInsightsScreen(state(shiva), onBack = { back = true }) } }
        onNodeWithText("540 / 1,080").assertExists()
        onNodeWithText("540 to go").assertExists()
        onNodeWithText("Current streak").assertExists()
        onNodeWithText("1 day").assertExists()
        onNodeWithText("5 days").assertExists()
        onNodeWithText("1,200 on 20 Nov 2026").assertExists()
        onNodeWithText("300").assertExists()
        onNodeWithText("Daily history since 20 Nov 2026. Japa from before that is only in the total.").assertExists()
        onNodeWithTag(TestTags.INSIGHTS).performScrollToNode(hasContentDescription("$today: 108"))
        // The chart's own stats line would only cover the days drawn.
        onNodeWithText("Today 108 · best 108 · avg 108").assertDoesNotExist()
        onNodeWithContentDescription("Back").performClick()
        assertTrue(back)
    }

    @Test
    fun screen_saysWhenTheGoalIsReachedOrTheCountIsLocked() = runComposeUiTest {
        setContent { PranaTheme { CountInsightsScreen(state(over), onBack = {}) } }
        onNodeWithText("Goal reached").assertExists()
    }

    @Test
    fun screen_withoutHistoryShowsTheTotalAndAHint() = runComposeUiTest {
        setContent { PranaTheme { CountInsightsScreen(state(gayatri, CountStats()), onBack = {}) } }
        onNodeWithText("324").assertExists()
        onNodeWithText("No daily history yet. Japa you count from now is recorded day by day, with your streaks.")
            .assertExists()
        onNodeWithText("Current streak").assertDoesNotExist()
        onNodeWithText("Daily progress").assertDoesNotExist()
    }

    @Test
    fun screen_whileLoadingShowsOnlyTitle() = runComposeUiTest {
        setContent { PranaTheme { CountInsightsScreen(CountInsightsState(), onBack = {}) } }
        onNodeWithText("Insights").assertExists()
        onNodeWithTag(TestTags.INSIGHTS).assertDoesNotExist()
    }

    @Test
    fun viewModel_movesOnAtMidnight() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val repository = FakeCountsRepository()
            repository.create("Gayatri", null)
            repository.dailyTotals.value = mapOf(1L to listOf(DayTotal(today, 5)))
            val viewModel = CountInsightsViewModel(1, ObserveCountInsightsUseCase(repository), currentDay)
            assertEquals(5, viewModel.state.first { !it.isLoading }.stats.today)

            clock.time += 1.days
            backgroundScope.launch { currentDay.follow() }

            val tomorrow = today.plus(DatePeriod(days = 1))
            val state = viewModel.state.first { it.today == tomorrow }
            assertEquals(0, state.stats.today)
            assertEquals(tomorrow, state.days.last().day)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun viewModel_countsTheWholeHistoryButDrawsSixtyDays() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val repository = FakeCountsRepository()
            repository.create("Gayatri", null)
            val first = LocalDate(2026, 1, 1)
            repository.dailyTotals.value = mapOf(1L to (0..99).map { DayTotal(first.plus(DatePeriod(days = it)), 1) })
            val viewModel =
                CountInsightsViewModel(1, ObserveCountInsightsUseCase(repository), currentDay)

            val state = viewModel.state.first { !it.isLoading }

            assertEquals(100, state.stats.longestStreak)
            assertEquals(first, state.stats.since)
            assertTrue(state.days.size <= 60)
            assertEquals(today, state.days.last().day)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun viewModel_drawsDaysAfterTodayOnlyWhenTheyHoldJapa() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val repository = FakeCountsRepository()
            repository.create("Gayatri", null)
            repository.create("Shiva", null)
            val tomorrow = today.plus(DatePeriod(days = 1))
            repository.dailyTotals.value = mapOf(
                1L to listOf(DayTotal(today, 5), DayTotal(tomorrow, 0)),
                2L to listOf(DayTotal(today, 5), DayTotal(tomorrow, 3)),
            )
            suspend fun lastDrawn(id: Long) =
                CountInsightsViewModel(id, ObserveCountInsightsUseCase(repository), currentDay)
                    .state.first { !it.isLoading }.days.last().day

            assertEquals(today, lastDrawn(1))
            assertEquals(tomorrow, lastDrawn(2))
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun viewModel_reportsAMissingCount() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val viewModel = CountInsightsViewModel(
                9,
                ObserveCountInsightsUseCase(FakeCountsRepository()),
                currentDay,
            )
            val state = viewModel.state.first { !it.isLoading }
            assertTrue(state.isMissing)
            assertEquals(emptyList(), state.days)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun rowMenu_opensInsightsForALockedCountToo() = runComposeUiTest {
        var opened: Long? = null
        val intents = mutableListOf<CountListIntent>()
        val locked = finished.copy(completedAt = Fixtures.started)
        val state = listState.copy(
            overview = listState.overview.copy(
                groups = emptyList(),
                ungrouped = listOf(locked),
                completed = emptyList(),
            ),
        )
        val pages = OpenInsights(count = { opened = it })
        setContent {
            PranaTheme { CountListScreen(state, { intents += it }, onOpenCount = {}, onOpenInsights = pages) }
        }
        onNodeWithText("Completed (1)", substring = true).performClick()
        onNodeWithTag(TestTags.ROW_MENU).performClick()
        onNodeWithText("Insights").performClick()
        assertEquals(locked.id, opened)
        assertTrue(intents.none { it is CountListIntent.OpenDialog })
    }

    @Test
    fun counterScreen_opensInsights() = runComposeUiTest {
        var opened = false
        setContent {
            PranaTheme {
                CounterScreen(
                    CounterState(isLoading = false, count = shiva),
                    {},
                    onBack = {},
                    onOpenInsights = { opened = true },
                )
            }
        }
        onNodeWithContentDescription("Insights").performClick()
        assertTrue(opened)
    }
}
