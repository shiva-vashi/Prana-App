package com.shivavashi.prana.feature.counter

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.domain.usecase.CountStats
import com.shivavashi.prana.domain.usecase.CountsUseCases
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.feature.counter.Fixtures.listState
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.common.UiError
import com.shivavashi.prana.feature.counter.deleted.DeletedCountsIntent
import com.shivavashi.prana.feature.counter.deleted.DeletedCountsScreen
import com.shivavashi.prana.feature.counter.deleted.DeletedCountsState
import com.shivavashi.prana.feature.counter.deleted.DeletedCountsViewModel
import com.shivavashi.prana.feature.counter.insights.AllInsightsScreen
import com.shivavashi.prana.feature.counter.insights.AllInsightsState
import com.shivavashi.prana.feature.counter.insights.AllInsightsViewModel
import com.shivavashi.prana.feature.counter.list.CountListIntent
import com.shivavashi.prana.feature.counter.list.CountListScreen
import com.shivavashi.prana.feature.counter.list.OpenInsights
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.DayTotal
import com.shivavashi.prana.model.DeletedCount
import com.shivavashi.prana.testing.FakeClock
import com.shivavashi.prana.testing.FakeCountsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** The insights of all japa, and the deleted counts behind them. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class AllInsightsTest {

    private val today = LocalDate(2026, 11, 27)
    private val yesterday = LocalDate(2026, 11, 26)
    private val currentDay = CurrentDay(FakeClock(today)) { TimeZone.UTC }
    private val repository = FakeCountsRepository()
    private val useCases = CountsUseCases(repository)

    private val noon = Instant.parse("2026-11-20T12:00:00Z")
    private val named = DeletedCount(Count(4, "Gayatri", 540, 1_080, noon), deletedAt = noon)
    private val unnamed = DeletedCount(Count(2, "", 40, null, noon), deletedAt = null)

    private val state = AllInsightsState(
        isLoading = false,
        total = 1_500,
        withoutDays = 500,
        stats = CountStats(today = 108, currentStreak = 2, longestStreak = 5, since = LocalDate(2026, 11, 20)),
        days = listOf(DayTotal(yesterday, 892), DayTotal(today, 108)),
        today = today,
        deletedCounts = 3,
    )

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun viewModel_addsUpEveryCount_deletedOnesIncluded() = runTest {
        repository.create("Kept", null)
        repository.create("Deleted", null)
        repository.dailyTotals.value = mapOf(
            1L to listOf(DayTotal(yesterday, 100), DayTotal(today, 8)),
            2L to listOf(DayTotal(today, 100)),
        )
        repository.delete(2)

        val state = AllInsightsViewModel(useCases, currentDay).state.first { !it.isLoading }

        assertEquals(208, state.total)
        assertEquals(0, state.withoutDays)
        assertEquals(108, state.stats.today)
        assertEquals(2, state.stats.currentStreak)
        assertEquals(listOf(DayTotal(yesterday, 100), DayTotal(today, 108)), state.days)
        assertEquals(1, state.deletedCounts)
    }

    @Test
    fun screen_showsTheTotalTheStreaksAndTheChart_andLeadsToTheDeletedCounts() = runComposeUiTest {
        var opened = false
        setContent { PranaTheme { AllInsightsScreen(state, onOpenDeleted = { opened = true }, onBack = {}) } }
        onNodeWithText("1,500").assertExists()
        onNodeWithText("500 of it came from an older backup, without its days.").assertExists()
        onNodeWithText("Daily history since 20 Nov 2026, with the japa of counts you deleted.").assertExists()
        onNodeWithTag(TestTags.INSIGHTS).performScrollToNode(hasContentDescription("$today: 108"))
        onNodeWithTag(TestTags.INSIGHTS).performScrollToNode(hasTestTag(TestTags.OPEN_DELETED))
        onNodeWithText("Deleted counts (3)").performClick()
        assertTrue(opened)
    }

    @Test
    fun screen_withoutHistoryOrDeletedCounts_showsOnlyAHint() = runComposeUiTest {
        setContent { PranaTheme { AllInsightsScreen(AllInsightsState(isLoading = false), {}, {}) } }
        onNodeWithText("No daily history yet", substring = true).assertExists()
        onNodeWithText("older backup", substring = true).assertDoesNotExist()
        onNodeWithTag(TestTags.OPEN_DELETED).assertDoesNotExist()
    }

    @Test
    fun theList_leadsToThem_andNoUndoOutlivesThat() = runComposeUiTest {
        var opened = false
        val intents = mutableListOf<CountListIntent>()
        val pages = OpenInsights(all = { opened = true })
        setContent {
            PranaTheme { CountListScreen(listState, { intents += it }, onOpenCount = {}, onOpenInsights = pages) }
        }
        onNodeWithContentDescription("Japa insights").performClick()
        assertTrue(opened)
        assertEquals(CountListIntent.ClearUndo, intents.last())
    }

    @Test
    fun deletedCounts_saysHowMuchTheyHadAndRestoresOne() = runComposeUiTest {
        val intents = mutableListOf<DeletedCountsIntent>()
        val state = DeletedCountsState(isLoading = false, counts = listOf(named, unnamed))
        setContent { PranaTheme { DeletedCountsScreen(state, { intents += it }, onBack = {}) } }
        onNodeWithText("540 / 1,080 · deleted 20 Nov 2026").assertExists()
        onNodeWithText("40 · its name wasn’t kept").assertExists()
        onNodeWithContentDescription("Restore “Gayatri”").performClick()
        onNodeWithContentDescription("Restore “Japa from 20 Nov 2026”").performClick()
        val expected = listOf<DeletedCountsIntent>(
            DeletedCountsIntent.Restore(4, "Gayatri"),
            DeletedCountsIntent.Restore(2, "Japa from 20 Nov 2026"),
        )
        assertEquals(expected, intents)
    }

    @Test
    fun deletedCounts_saysWhenThereAreNone() = runComposeUiTest {
        setContent { PranaTheme { DeletedCountsScreen(DeletedCountsState(isLoading = false), {}, onBack = {}) } }
        onNodeWithText("No deleted counts.").assertExists()
    }

    @Test
    fun deletedCounts_saysWhatHappened() = runComposeUiTest {
        val state = DeletedCountsState(isLoading = false, restored = "Gayatri")
        setContent { PranaTheme { DeletedCountsScreen(state, {}, onBack = {}) } }
        waitForIdle()
        onNodeWithText("“Gayatri” is back in your list").assertExists()
    }

    @Test
    fun deletedViewModel_bringsACountBack_withTheTitleOfThePageIfItHasNone() = runTest {
        repository.deleted.value = listOf(named, unnamed)
        val viewModel = DeletedCountsViewModel(useCases)

        viewModel.onIntent(DeletedCountsIntent.Restore(2, "Japa from then"))
        viewModel.onIntent(DeletedCountsIntent.Restore(4, "Gayatri"))

        val state = viewModel.state.first { !it.isLoading }
        assertEquals(emptyList(), state.counts)
        assertEquals("Gayatri", state.restored)
        assertEquals(listOf("Japa from then", "Gayatri"), repository.counts.map { it.title })

        viewModel.onIntent(DeletedCountsIntent.MessageShown)
        assertNull(viewModel.state.first { !it.isLoading }.restored)
    }

    @Test
    fun deletedViewModel_reportsAFailure_andKeepsTheCount() = runTest {
        repository.deleted.value = listOf(named)
        repository.failWrites = true
        val viewModel = DeletedCountsViewModel(useCases)
        viewModel.onIntent(DeletedCountsIntent.Restore(4, "Gayatri"))
        val state = viewModel.state.first { !it.isLoading }
        assertEquals(UiError.Storage, state.error)
        assertNull(state.restored)
        assertEquals(listOf(named), state.counts)
    }
}
