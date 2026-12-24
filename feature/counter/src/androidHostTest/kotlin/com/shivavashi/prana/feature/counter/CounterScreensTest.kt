package com.shivavashi.prana.feature.counter

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.StateRestorationTester
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.domain.usecase.CountListOverview
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.detail.CounterDialog
import com.shivavashi.prana.feature.counter.detail.CounterIntent
import com.shivavashi.prana.feature.counter.detail.CounterScreen
import com.shivavashi.prana.feature.counter.detail.CounterState
import com.shivavashi.prana.feature.counter.groups.GroupDialog
import com.shivavashi.prana.feature.counter.list.CountListIntent
import com.shivavashi.prana.feature.counter.list.CountListScreen
import com.shivavashi.prana.feature.counter.list.CountListState
import com.shivavashi.prana.feature.counter.list.GroupIntent
import com.shivavashi.prana.feature.counter.list.GroupScreen
import com.shivavashi.prana.feature.counter.list.GroupState
import com.shivavashi.prana.feature.counter.list.ListDialog
import com.shivavashi.prana.feature.counter.list.ListNotice
import com.shivavashi.prana.feature.counter.list.OpenInsights
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.model.GroupProgress
import kotlinx.datetime.LocalDate
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/** UI behavior for the list and the three counter views. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class CounterScreensTest {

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

    @Test
    fun listShowsCountsAndOpensNewCount() = runComposeUiTest {
        val intents = mutableListOf<CountListIntent>()
        setContent { PranaTheme { CountListScreen(listState, { intents += it }, onOpenCount = {}) } }
        onNodeWithText("Navaratri Sadhana").assertExists()
        onNodeWithText("For family well-being").assertExists()
        onNodeWithTag(TestTags.NEW_COUNT).performClick()
        onNodeWithText("New count").performClick()
        assertEquals(CountListIntent.NewCount(), intents.last())
        onNodeWithTag(TestTags.NEW_COUNT).performClick()
        onNodeWithTag(TestTags.NEW_GROUP).performClick()
        assertEquals(CountListIntent.OpenDialog(ListDialog.NewGroup()), intents.last())
    }

    @Test
    fun aCompletedGroup_doesNotSayHowEarlyItWas() = runComposeUiTest {
        // The days left are counted from today, so they shrink every day after the target was reached.
        val done = navaratri.copy(done = 10_000)
        val state = listState.copy(overview = listState.overview.copy(groups = listOf(done)))
        setContent { PranaTheme { CountListScreen(state, {}, onOpenCount = {}) } }
        onNodeWithText("✓ Goal completed").assertExists()
    }

    @Test
    fun noticeIsShownBeforeItIsCleared() = runComposeUiTest {
        val intents = mutableListOf<CountListIntent>()
        setContent {
            PranaTheme {
                val state = listState.copy(notice = ListNotice.GroupExists("Ekadashi"))
                CountListScreen(state, { intents += it }, onOpenCount = {})
            }
        }
        onNodeWithText("Group \u201CEkadashi\u201D already exists").assertExists()
        assertTrue(CountListIntent.NoticeShown !in intents)
    }

    @Test
    fun newGroupImportsFromCopiedLinkAndRejectsDuplicates() = runComposeUiTest {
        var clip = "Join: prana://group?n=Navaratri%20Sadhana&t=500"
        val saved = mutableListOf<GroupInput>()
        setContent {
            PranaTheme {
                GroupDialog(
                    group = null,
                    memberIds = emptySet(),
                    allCounts = emptyList(),
                    existingNames = listOf("Navaratri Sadhana"),
                    onSave = { saved += it },
                    onDismiss = {},
                    readClipboard = { clip },
                )
            }
        }
        onNodeWithTag(TestTags.GROUP_IMPORT).performClick()
        onNodeWithTag(TestTags.GROUP_IMPORT_MESSAGE)
            .assertTextEquals("Group \u201CNavaratri Sadhana\u201D already exists.")
        clip = "prana://group?n=Ekadashi&t=1008&d=2026-12-11&s=Twice%20a%20month"
        onNodeWithTag(TestTags.GROUP_IMPORT).performClick()
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(GroupInput("Ekadashi", "Twice a month", 1008, LocalDate(2026, 12, 11), emptySet()), saved.single())
    }

    @Test
    fun groupDialog_keepsWhatWasTypedWhenThePhoneMakesThePageAnew() = runComposeUiTest {
        val saved = mutableListOf<GroupInput>()
        val phone = StateRestorationTester(this)
        phone.setContent {
            PranaTheme {
                GroupDialog(
                    group = navaratri.group,
                    memberIds = setOf(shiva.id, over.id),
                    allCounts = listOf(shiva, gayatri, over),
                    existingNames = emptyList(),
                    onSave = { saved += it },
                    onDismiss = {},
                    readClipboard = { null },
                )
            }
        }
        onNodeWithTag(TestTags.GROUP_NAME).performTextReplacement("Ekadashi")
        onNodeWithText("For family well-being").performTextReplacement("Twice a month")
        onNodeWithTag(TestTags.GROUP_TARGET).performTextReplacement("1008")
        onNodeWithText("Clear").performScrollTo().performClick()
        onNodeWithText("Gayatri").performScrollTo().performClick()

        phone.emulateSaveAndRestore()

        onNodeWithText("Target date (optional)").performScrollTo().assertExists()
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(GroupInput("Ekadashi", "Twice a month", 1008, null, setOf(1, 2, 3)), saved.single())
    }

    @Test
    fun groupDialog_keepsItsDate() = runComposeUiTest {
        val saved = mutableListOf<GroupInput>()
        var date = LocalDate(2026, 12, 20)
        val phone = StateRestorationTester(this)
        phone.setContent {
            PranaTheme {
                GroupDialog(
                    group = navaratri.group.copy(targetDate = date),
                    memberIds = emptySet(),
                    allCounts = emptyList(),
                    existingNames = emptyList(),
                    onSave = { saved += it },
                    onDismiss = {},
                    readClipboard = { null },
                )
            }
        }
        date = LocalDate(2027, 1, 1) // to tell the kept date from the group's own
        phone.emulateSaveAndRestore()
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(LocalDate(2026, 12, 20), saved.single().targetDate)
    }

    @Test
    @Config(qualifiers = "w411dp-h900dp")
    fun counterTitle_isShownInFullAtNormalAndLargeFontSizes() = runComposeUiTest {
        var fontScale by mutableStateOf(1f)
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                PranaTheme { CounterScreen(counter(shiva, CounterViewMode.CLASSIC), {}, onBack = {}) }
            }
        }
        listOf(1f, 1.3f, 2f).forEach { scale ->
            fontScale = scale
            waitForIdle()
            val title = onNodeWithTag(TestTags.COUNTER_TITLE).fetchSemanticsNode()
            val layouts = mutableListOf<TextLayoutResult>()
            assertTrue(title.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts) == true)
            val layout = layouts.single()
            assertFalse(layout.isLineEllipsized(layout.lineCount - 1), "title cut at font scale $scale")
            // Nothing sticks out of the bar: the title starts below its top edge.
            assertTrue(title.boundsInRoot.top > 0f, "title clipped at font scale $scale")
        }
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
        setContent {
            PranaTheme {
                CounterScreen(
                    counter(over, CounterViewMode.BIG_PLUS),
                    { intents += it },
                    onBack = {},
                )
            }
        }
        onNodeWithText("of 1,080  ✓ +5 over").assertExists()
        onNodeWithTag(TestTags.BIG_BUTTON).performClick()
        assertEquals(CounterIntent.Increment, intents.last())
    }

    @Test
    fun bigMinusWithoutGoalAsksForGoal() = runComposeUiTest {
        val intents = mutableListOf<CounterIntent>()
        setContent {
            PranaTheme {
                CounterScreen(
                    counter(gayatri, CounterViewMode.BIG_MINUS),
                    { intents += it },
                    onBack = {},
                )
            }
        }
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

    @Test
    fun groupHeaderShowsJapasAndDaysLeft() = runComposeUiTest {
        setContent { PranaTheme { CountListScreen(listState, {}, onOpenCount = {}) } }
        onNodeWithText("2,700 / 10,000 japa").assertExists()
        onNodeWithText("23 days left · ~305/day").assertExists()
        // The Groups heading pushes the second group below the fold; scroll the lazy list to it.
        onNodeWithTag(TestTags.LIST).performScrollToNode(hasText("12,450 / 100,000 japa"))
        onNodeWithText("12,450 / 100,000 japa").assertExists()
    }

    @Test
    fun activeHeadingHidesAndShowsGroups() = runComposeUiTest {
        setContent { PranaTheme { CountListScreen(listState, {}, onOpenCount = {}) } }
        onNodeWithTag(TestTags.ACTIVE_TOGGLE).performClick()
        onNodeWithText("2,700 / 10,000 japa").assertDoesNotExist()
        onNodeWithTag(TestTags.ACTIVE_TOGGLE).performClick()
        onNodeWithText("2,700 / 10,000 japa").assertExists()
    }

    @Test
    fun tappingGroupOpensGroupPage() = runComposeUiTest {
        var opened: Long? = null
        setContent { PranaTheme { CountListScreen(listState, {}, onOpenCount = {}, onOpenGroup = { opened = it }) } }
        onNodeWithText("2,700 / 10,000 japa").performClick()
        assertEquals(navaratri.group.id, opened)
    }

    @Test
    fun groupPageAddsCountWithoutOpening() = runComposeUiTest {
        val intents = mutableListOf<GroupIntent>()
        setContent {
            PranaTheme {
                GroupScreen(GroupState(navaratri, isLoading = false), { intents += it }, {}, OpenInsights(), {})
            }
        }
        onNodeWithTag(TestTags.GROUP_NEW_COUNT).performClick()
        assertEquals(GroupIntent.NewCount, intents.last())
    }

    @Test
    fun groupPage_saysWhenItIsShown_soThatReachedCountsLock() = runComposeUiTest {
        val intents = mutableListOf<GroupIntent>()
        setContent {
            PranaTheme {
                GroupScreen(GroupState(navaratri, isLoading = false), { intents += it }, {}, OpenInsights(), {})
            }
        }
        waitForIdle()
        assertEquals(listOf<GroupIntent>(CountListIntent.Shown), intents)
    }

    @Test
    fun counterShowsGroupLines() = runComposeUiTest {
        val state = counter(shiva, CounterViewMode.BIG_PLUS).copy(groups = listOf(navaratri, yearly))
        setContent { PranaTheme { CounterScreen(state, {}, onBack = {}) } }
        onNodeWithText("Navaratri Sadhana · 2,700 / 10,000 japa · 23 days left · ~305/day").assertExists()
    }
}
