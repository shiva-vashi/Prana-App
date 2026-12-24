package com.shivavashi.prana.feature.sankalpa

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.VowTarget
import com.shivavashi.prana.model.vowProgress
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/** The vows that aren't daily, on both pages. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class SankalpaKindsTest {

    private val sent = mutableListOf<Any>()

    /** A Tuesday. */
    private val start = LocalDate(2026, 12, 1)
    private val today = LocalDate(2026, 12, 12)
    private val yesterday = LocalDate(2026, 12, 11)
    private val once = Vow(1, "Kashi", "", listOf("Go to Kashi"), 19, start, false, rhythm = VowRhythm.Once())
    private val verses = once.copy(
        id = 2,
        name = "Gita",
        actions = emptyList(),
        length = 50,
        rhythm = VowRhythm.Once(VowTarget(700, "verses")),
        amounts = mapOf(start to 200, yesterday to 20, today to 12),
    )
    private val japa = once.copy(
        id = 3,
        name = "Lakh",
        actions = emptyList(),
        length = 84,
        rhythm = VowRhythm.Once(VowTarget(100_000, unit = null)),
        japa = mapOf(start to 27_000L),
    )

    private fun ComposeUiTest.show(vararg vows: Vow, shownVowId: Long? = null) = setContent {
        val (active, closed) = vows.toList().partition { it.status == VowStatus.ACTIVE }
        val state =
            SankalpaState(active.map { ActiveVow(it, vowProgress(it, today), today) }, closed, isLoading = false)
        SankalpaScreen(state, sent::add, {}, {}, shownVowId)
    }

    private fun ComposeUiTest.assertListShows(vararg texts: String) = texts.forEach {
        onNodeWithTag(SankalpaTags.LIST).performScrollToNode(hasText(it))
    }

    private fun ComposeUiTest.scrollTo(tag: String) =
        onNodeWithTag(SankalpaTags.LIST).performScrollToNode(hasTestTag(tag))

    @Test
    fun today_countsOnlyWhatIsDueToday() = runComposeUiTest {
        // The 12th is a Saturday.
        val saturday = once.copy(
            id = 4,
            name = "Fast",
            rhythm = VowRhythm.Weekly(setOf(DayOfWeek.SATURDAY)),
            length = 3,
        )
        val sunday = saturday.copy(id = 5, rhythm = VowRhythm.Weekly(setOf(DayOfWeek.SUNDAY)))
        val lastDay = once.copy(id = 6, length = 12)
        show(once, saturday, sunday, lastDay, verses)
        assertListShows("0 of 2 done", "On any day", "7 days left", "Numbers", "232 of 700 verses")
        onNodeWithTag(SankalpaTags.tick(5, today, 0)).assertDoesNotExist()
        scrollTo(SankalpaTags.tick(1, today, 0))
        onNodeWithTag(SankalpaTags.tick(1, today, 0)).performClick()
        assertEquals(listOf<Any>(SankalpaIntent.SetDone(once, today, 0, isDone = true)), sent)
    }

    @Test
    fun aMonthlyAction_staysTickedForTheRestOfTheMonth() = runComposeUiTest {
        show(once.copy(rhythm = VowRhythm.Monthly(null), length = 3, done = mapOf(start to setOf(0))))
        assertListShows("Nothing to tick today.")
        onNodeWithTag(SankalpaTags.tick(1, today, 0)).assertIsOn()
        onNodeWithText("19 days left").assertDoesNotExist()
    }

    @Test
    fun aVowThatStartsLater_onlySaysWhen() = runComposeUiTest {
        show(once.copy(rhythm = VowRhythm.Daily, startDay = LocalDate(2027, 1, 1)))
        assertListShows("Nothing to tick today.")
        onNodeWithTag(SankalpaTags.TAB_PREFIX + SankalpaTab.SANKALPAS).performClick()
        assertListShows("Starts 1 Jan 2027")
    }

    @Test
    fun aVowThatStartsLater_isRemovedAndNotEnded() = runComposeUiTest {
        show(once.copy(startDay = LocalDate(2027, 1, 1)), shownVowId = 1)
        scrollTo(SankalpaTags.REMOVE_PREFIX + 1)
        onNodeWithTag(SankalpaTags.END_PREFIX + 1).assertDoesNotExist()
        onNodeWithTag(SankalpaTags.REMOVE_PREFIX + 1).performClick()
        assertEquals(listOf<Any>(SankalpaIntent.Remove(1)), sent)
    }

    @Test
    fun thePercentage_isNeverOneTooLow() = runComposeUiTest {
        // As decimals these three come out just below.
        val vows = listOf(29, 57, 58).map {
            verses.copy(
                id = it.toLong(),
                rhythm = VowRhythm.Once(VowTarget(100, "verses")),
                amounts = mapOf(start to it),
            )
        }
        show(*vows.toTypedArray())
        onNodeWithTag(SankalpaTags.TAB_PREFIX + SankalpaTab.SANKALPAS).performClick()
        assertListShows("29%", "57%", "58%")
    }

    @Test
    fun rows_sayHowFarEachKindIs() = runComposeUiTest {
        val weekly = once.copy(id = 4, name = "Fast", rhythm = VowRhythm.Weekly(setOf(DayOfWeek.MONDAY)), length = 16)
        val monthly = weekly.copy(id = 5, name = "Temple", rhythm = VowRhythm.Monthly(15), length = 12)
        show(once, verses, japa, weekly, monthly)
        onNodeWithTag(SankalpaTags.TAB_PREFIX + SankalpaTab.SANKALPAS).performClick()
        assertListShows("7 days left", "Last day: 19 Dec 2026", "33%", "27%", "Week 2 of 16", "Month 1 of 12")
        scrollTo(SankalpaTags.HEADER_PREFIX + 4)
        onNodeWithTag(SankalpaTags.HEADER_PREFIX + 4).performClick()
        assertListShows("16 weeks, on Mon:", "Kept: 0 · Missed: 1")
    }

    @Test
    fun aNumber_isAddedToAndCorrected() = runComposeUiTest {
        show(verses, shownVowId = 2)
        // 468 left on 39 days.
        assertListShows("232 of 700 verses", "468 left · about 12 a day", "Last day: 19 Jan 2027")
        onNodeWithTag(SankalpaTags.ADD_AMOUNT_PREFIX + 2).performScrollTo().performClick()
        onNodeWithTag(SankalpaTags.SAVE_AMOUNT).assertIsNotEnabled()
        onNodeWithTag(SankalpaTags.AMOUNT).performTextReplacement("30")
        onNodeWithTag(SankalpaTags.SAVE_AMOUNT).performClick()
        onNodeWithTag(SankalpaTags.AMOUNT).assertDoesNotExist()

        onNodeWithTag(SankalpaTags.amountOf(2, yesterday)).performScrollTo().performClick()
        onNodeWithTag(SankalpaTags.AMOUNT).assertTextContains("20").performTextReplacement("0")
        onNodeWithTag(SankalpaTags.SAVE_AMOUNT).performClick()
        assertEquals(
            listOf<Any>(
                SankalpaIntent.SetAmount(verses, today, 42),
                SankalpaIntent.SetAmount(verses, yesterday, 0),
            ),
            sent,
        )
    }

    @Test
    fun aJapaTarget_countsByItself() = runComposeUiTest {
        show(japa)
        // 73,000 left on 73 days.
        assertListShows("27,000 of 100,000 japa", "About 1,000 a day")
        onNodeWithTag(SankalpaTags.ADD_AMOUNT_PREFIX + 3).assertDoesNotExist()
        onNodeWithTag(SankalpaTags.TAB_PREFIX + SankalpaTab.SANKALPAS).performClick()
        onNodeWithTag(SankalpaTags.HEADER_PREFIX + 3).performClick()
        assertListShows("73,000 left · about 1,000 a day")
        onNodeWithTag(SankalpaTags.amountOf(3, today)).assertDoesNotExist()
    }

    @Test
    fun history_saysWhenItWasDoneOrHowFarItGot() = runComposeUiTest {
        show(
            once.copy(status = VowStatus.COMPLETED, closedDay = today),
            verses.copy(status = VowStatus.ENDED, closedDay = today),
        )
        onNodeWithTag(SankalpaTags.TAB_PREFIX + SankalpaTab.HISTORY).performClick()
        assertListShows("Done on 12 Dec 2026", "1 Dec 2026 to 12 Dec 2026", "232 of 700 verses")
        scrollTo(SankalpaTags.HEADER_PREFIX + 1)
        onNodeWithTag(SankalpaTags.HEADER_PREFIX + 1).performClick()
        assertListShows("Once, by 19 Dec 2026:", "• Go to Kashi")
    }

    /** The form with [terms], which keeps what is typed as the ViewModel does. */
    private fun ComposeUiTest.showForm(terms: VowTerms): () -> VowTerms {
        var state by mutableStateOf(NewVowState("Name", listOf("Fast"), terms = terms))
        setContent {
            NewVowScreen(
                state,
                onIntent = { if (it is NewVowIntent.ChangeTerms) state = state.copy(terms = it.terms) },
                onBack = {},
                today = today,
            )
        }
        tap(SankalpaTags.RHYTHM)
        return { state.terms }
    }

    private fun ComposeUiTest.tap(tag: String) = onNodeWithTag(tag).performScrollTo().performClick()

    @Test
    fun form_saysWhatIsChosen() = runComposeUiTest {
        val lastDay = LocalDate(2027, 3, 6)
        var state by mutableStateOf(NewVowState("Name", listOf("Lamp ", "Shloka", "")))
        var added = 0
        setContent { NewVowScreen(state, { if (it == NewVowIntent.AddAction) added++ }, {}, today) }
        onNodeWithText("Every day · 21 days").assertExists()
        onNodeWithTag(SankalpaTags.LENGTH).assertDoesNotExist()
        onNodeWithText("Lamp, Shloka").assertExists()
        onNodeWithTag(SankalpaTags.ACTION_PREFIX + 0).assertDoesNotExist()
        tap(SankalpaTags.ACTIONS)
        onNodeWithTag(SankalpaTags.ACTION_PREFIX + 0).assertExists()
        onNodeWithTag(SankalpaTags.ADD_ACTION).performClick()
        assertEquals(1, added)
        onNodeWithTag(SankalpaTags.PART_DONE).performClick()
        onNodeWithTag(SankalpaTags.ACTION_PREFIX + 0).assertDoesNotExist()

        listOf(
            VowTerms(RhythmChoice.WEEK, setOf(DayOfWeek.THURSDAY, DayOfWeek.MONDAY)) to "Mon, Thu · 21 weeks",
            VowTerms(RhythmChoice.MONTH) to "Every month, any day · 21 months",
            VowTerms(RhythmChoice.MONTH, hasMonthDay = true, monthDay = "15", firstDay = LocalDate(2027, 1, 1)) to
                "Every month on day 15 · 21 months · Starts 1 Jan 2027",
            VowTerms(RhythmChoice.DATE) to "Not filled in yet",
            VowTerms(RhythmChoice.DATE, lastDay = lastDay) to "By 6 Mar 2027",
            VowTerms(RhythmChoice.DATE, hasTarget = true, amount = "700", unit = "verses", lastDay = lastDay) to
                "700 verses · By 6 Mar 2027",
        ).forEach { (terms, summary) ->
            state = state.copy(terms = terms)
            onNodeWithText(summary).assertExists()
        }
        // A number has no actions.
        onNodeWithTag(SankalpaTags.ACTIONS).assertDoesNotExist()
        state = NewVowState()
        onNodeWithText("Not filled in yet").assertExists()
    }

    @Test
    fun form_choosesDaysOfTheWeek() = runComposeUiTest {
        val terms = showForm(VowTerms(weekdays = setOf(DayOfWeek.MONDAY)))
        onNodeWithTag(SankalpaTags.WEEKDAY_PREFIX + DayOfWeek.MONDAY).assertDoesNotExist()
        tap(SankalpaTags.RHYTHM_PREFIX + RhythmChoice.WEEK)
        onNodeWithTag(SankalpaTags.WEEKDAY_PREFIX + DayOfWeek.MONDAY).assertIsNotEnabled()
        tap(SankalpaTags.WEEKDAY_PREFIX + DayOfWeek.THURSDAY)
        tap(SankalpaTags.WEEKDAY_PREFIX + DayOfWeek.MONDAY)
        assertEquals(VowTerms(RhythmChoice.WEEK, setOf(DayOfWeek.THURSDAY)), terms())
        onNodeWithText("Weeks").assertExists()
        onNodeWithText("Start again after a miss").assertExists()
    }

    @Test
    fun form_choosesADayOfTheMonth() = runComposeUiTest {
        val terms = showForm(VowTerms(RhythmChoice.MONTH))
        onNodeWithTag(SankalpaTags.MONTH_DAY).assertDoesNotExist()
        tap(SankalpaTags.MONTH_PREFIX + true)
        onNodeWithText("Enter a number from 1 to 31.").assertDoesNotExist()
        onNodeWithTag(SankalpaTags.MONTH_DAY).performScrollTo().performTextReplacement("32")
        onNodeWithText("Enter a number from 1 to 31.").assertExists()
        onNodeWithTag(SankalpaTags.PART_DONE).performClick()
        onNodeWithTag(SankalpaTags.BEGIN).assertIsNotEnabled()
        assertEquals(VowTerms(RhythmChoice.MONTH, hasMonthDay = true, monthDay = "32"), terms())
    }

    @Test
    fun form_makesANumber() = runComposeUiTest {
        val terms = showForm(VowTerms(RhythmChoice.DATE, lastDay = LocalDate(2026, 12, 21)))
        onNodeWithText("10 days").assertExists()
        // A single date has nothing to start again, and no length of its own.
        onNodeWithTag(SankalpaTags.RESTART).assertDoesNotExist()
        onNodeWithTag(SankalpaTags.LENGTH).assertDoesNotExist()
        tap(SankalpaTags.TARGET_PREFIX + true)
        onNodeWithTag(SankalpaTags.ACTION_PREFIX + 0).assertDoesNotExist()
        onNodeWithTag(SankalpaTags.TARGET_AMOUNT).performScrollTo().performTextReplacement("695")
        onNodeWithTag(SankalpaTags.UNIT).performScrollTo().performTextReplacement("verses")
        onNodeWithText("About 70 a day").assertExists()
        tap(SankalpaTags.COUNTS_JAPA)
        onNodeWithTag(SankalpaTags.UNIT).assertDoesNotExist()
        assertEquals(listOf("695", "verses", "true"), terms().run { listOf(amount, unit, countsJapa.toString()) })
    }

    @Test
    fun form_saysWhenItsLastDayIsNoGoodAnyMore() = runComposeUiTest {
        // It was open since a day before the last one.
        var state by mutableStateOf(
            NewVowState("Name", listOf("Fast"), terms = VowTerms(RhythmChoice.DATE, lastDay = yesterday)),
        )
        setContent { NewVowScreen(state, {}, {}, today) }
        onNodeWithTag(SankalpaTags.BEGIN).assertIsNotEnabled()
        onNodeWithText("Not filled in yet").assertExists()
        tap(SankalpaTags.RHYTHM)
        val error = "Choose a last day on or after the first day, within 3,650 days."
        onNodeWithText(error).assertExists()
        // The calendar has nothing chosen, because that day can't be.
        tap(SankalpaTags.LAST_DAY)
        onNodeWithText("OK").assertIsNotEnabled()
        onNodeWithText("Cancel").performClick()
        listOf(LocalDate(2036, 12, 8) to false, LocalDate(2036, 12, 9) to true).forEach { (lastDay, isTooFar) ->
            state = state.copy(terms = state.terms.copy(lastDay = lastDay))
            if (isTooFar) onNodeWithText(error).assertExists() else onNodeWithText(error).assertDoesNotExist()
        }
    }

    @Test
    fun form_picksItsDays() = runComposeUiTest {
        val terms = showForm(VowTerms(RhythmChoice.DATE, firstDay = LocalDate(2026, 12, 20)))
        tap(SankalpaTags.LAST_DAY)
        onNodeWithText("OK").assertIsNotEnabled()
        onNodeWithText("Cancel").performClick()
        onNodeWithText("OK").assertDoesNotExist()
        // The calendar opens on the day that is chosen.
        tap(SankalpaTags.FIRST_DAY)
        onNodeWithText("OK").performClick()
        assertEquals(LocalDate(2026, 12, 20), terms().firstDay)
        onNodeWithText("Choose").assertExists()
        onNodeWithTag(SankalpaTags.PART_DONE).performClick()
        onNodeWithText("Save").assertExists()
    }
}
