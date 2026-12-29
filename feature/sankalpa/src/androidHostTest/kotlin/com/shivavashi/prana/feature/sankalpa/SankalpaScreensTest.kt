package com.shivavashi.prana.feature.sankalpa

import android.app.Application
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.model.MAX_VOW_ACTIONS
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowPast
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.VowTarget
import com.shivavashi.prana.model.vowProgress
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What the two pages show and send. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class SankalpaScreensTest {

    private val sent = mutableListOf<Any>()
    private val start = LocalDate(2026, 12, 1)
    private val today = LocalDate(2026, 12, 12)
    private val vow = Vow(
        id = 1,
        name = "Morning practice",
        intention = "For my family's health",
        actions = listOf("Light the lamp", "Read one shloka", "No sweets"),
        length = 40,
        startDay = start,
        restartOnMiss = false,
        // Day 12: day 5 was missed, and today has two of three.
        done = (0..11).associate {
            start.plus(it, DateTimeUnit.DAY) to when (it) {
                4 -> setOf(0)
                11 -> setOf(0, 1)
                else -> setOf(0, 1, 2)
            }
        },
    )
    private val completed = vow.copy(
        id = 2,
        status = VowStatus.COMPLETED,
        closedDay = LocalDate(2027, 1, 9),
        keptTurns = 39,
        missedTurns = 1,
    )

    private fun active(vow: Vow = this.vow, today: LocalDate = this.today) =
        ActiveVow(vow, vowProgress(vow, today), today)

    private fun ComposeUiTest.show(state: SankalpaState) = setContent {
        SankalpaScreen(state, sent::add, onNewVow = { sent += "new" }, onBack = { sent += "back" })
    }

    private fun list(vararg active: ActiveVow, closed: List<Vow> = emptyList()) =
        SankalpaState(active.toList(), closed, isLoading = false)

    @Test
    fun openedForOneVow_showsItOpened() = runComposeUiTest {
        val vows = (1L..12L).map { active(vow.copy(id = it)) }
        setContent { SankalpaScreen(list(*vows.toTypedArray()), sent::add, {}, {}, shownVowId = 11) }
        onNodeWithTag(SankalpaTags.TAB_PREFIX + SankalpaTab.SANKALPAS).assertIsSelected()
        onNodeWithTag(SankalpaTags.HEADER_PREFIX + 11).assertExists()
        onNodeWithTag(SankalpaTags.HEADER_PREFIX + 1).assertDoesNotExist()
        onNodeWithText("For my family's health").assertExists()
    }

    @Test
    fun anOpenCard_hasEditAndTheEarlierResult() = runComposeUiTest {
        val edited = vow.copy(past = VowPast(earlierKept = 4, earlierMissed = 1))
        setContent {
            SankalpaScreen(list(active(edited)), sent::add, {}, {}, shownVowId = 1, onEditVow = { sent += it })
        }
        assertListShows("Before you changed it: kept 4, missed 1")
        onNodeWithTag(SankalpaTags.EDIT_PREFIX + 1).performScrollTo().performClick()
        assertEquals(listOf<Any>(1L), sent)
    }

    private fun ComposeUiTest.showForm(form: NewVowState) = setContent { NewVowScreen(form, sent::add, {}, today) }

    private fun editing(vow: Vow = this.vow) = vow.toForm().copy(isEditing = true, original = vow)

    @Test
    fun editing_isFilledInAndSaves() = runComposeUiTest {
        showForm(editing())
        onNodeWithText("Edit sankalpa").assertExists()
        onNodeWithText("Morning practice").assertExists()
        onNodeWithText("This begins the sankalpa again", substring = true).assertDoesNotExist()
        onNodeWithText("Save").assertIsEnabled().performClick()
        assertEquals(listOf<Any>(NewVowIntent.Begin), sent)
    }

    @Test
    fun editing_isEmptyUntilTheVowIsRead() = runComposeUiTest {
        showForm(NewVowState(isEditing = true))
        onNodeWithTag(SankalpaTags.NAME).assertDoesNotExist()
        onNodeWithTag(SankalpaTags.BEGIN).assertIsNotEnabled()
    }

    @Test
    fun editing_saysWhenItBeginsAgain() = runComposeUiTest {
        val form = editing()
        showForm(form.copy(terms = form.terms.copy(choice = RhythmChoice.MONTH), length = "3"))
        onNodeWithText("What you kept and missed until now stays on its card.", substring = true).assertExists()
    }

    @Test
    fun editing_saysWhenTheNumberGoes() = runComposeUiTest {
        val number = vow.copy(actions = emptyList(), rhythm = VowRhythm.Once(VowTarget(700, "verses")))
        val form = editing(number)
        showForm(form.copy(actions = listOf("Read"), terms = form.terms.copy(hasTarget = false)))
        onNodeWithText("without the number you have so far", substring = true).assertExists()
    }

    @Test
    fun editing_saysTheShortestLength() = runComposeUiTest {
        showForm(editing().copy(length = "11"))
        onNodeWithTag(SankalpaTags.BEGIN).assertIsNotEnabled()
        onNodeWithTag(SankalpaTags.RHYTHM).performScrollTo().performClick()
        onNodeWithText("Enter a number from 12 to 365.").assertExists()
    }

    private fun ComposeUiTest.open(tab: SankalpaTab) = onNodeWithTag(SankalpaTags.TAB_PREFIX + tab).performClick()

    private fun ComposeUiTest.scrollTo(tag: String) =
        onNodeWithTag(SankalpaTags.LIST).performScrollToNode(hasTestTag(tag))

    private fun ComposeUiTest.assertListShows(text: String) =
        onNodeWithTag(SankalpaTags.LIST).performScrollToNode(hasText(text))

    /** Opens or closes the card. */
    private fun ComposeUiTest.tapHeader(vowId: Long) {
        scrollTo(SankalpaTags.HEADER_PREFIX + vowId)
        onNodeWithTag(SankalpaTags.HEADER_PREFIX + vowId).performClick()
    }

    @Test
    fun empty_explainsAndOffersANewOne() = runComposeUiTest {
        show(list())
        onNodeWithText("A sankalpa is a vow", substring = true).assertExists()
        onNodeWithTag(SankalpaTags.TAB_PREFIX + SankalpaTab.TODAY).assertDoesNotExist()
        onNodeWithTag(SankalpaTags.NEW_FIRST).performClick()
        onNodeWithTag(SankalpaTags.NEW).performClick()
        onNodeWithContentDescription("Back").performClick()
        assertEquals(listOf<Any>("new", "new", "back"), sent)
    }

    @Test
    fun onlyPastOnes_offerANewOneBesideTheHistory() = runComposeUiTest {
        show(list(closed = listOf(completed)))
        onNodeWithTag(SankalpaTags.NEW_FIRST).assertExists()
        open(SankalpaTab.SANKALPAS)
        onNodeWithTag(SankalpaTags.NEW_FIRST).assertExists()
        open(SankalpaTab.HISTORY)
        onNodeWithTag(SankalpaTags.HEADER_PREFIX + 2).assertExists()
        // The new one's actions are in Today.
        onNodeWithTag(SankalpaTags.NEW).performClick()
        onNodeWithTag(SankalpaTags.TAB_PREFIX + SankalpaTab.TODAY).assertIsSelected()
    }

    @Test
    fun history_saysWhatComesThere() = runComposeUiTest {
        show(list(active()))
        open(SankalpaTab.HISTORY)
        onNodeWithText("Completed and ended sankalpas are kept here.").assertExists()
    }

    @Test
    fun today_hasTheActionsOfAllVows() = runComposeUiTest {
        val other = vow.copy(id = 3, name = "Gita reading", actions = listOf("Read one verse"), done = emptyMap())
        show(list(active(), active(other)))
        onNodeWithTag(SankalpaTags.TAB_PREFIX + SankalpaTab.TODAY).assertIsSelected()
        assertListShows("2 of 4 done")
        assertListShows("Done")
        assertListShows("Gita reading")
        scrollTo(SankalpaTags.tick(3, today, 0))
        onNodeWithTag(SankalpaTags.tick(3, today, 0)).assertIsOff()
        scrollTo(SankalpaTags.tick(1, today, 2))
        onNodeWithTag(SankalpaTags.tick(1, today, 2)).assertIsOff().performClick()
        scrollTo(SankalpaTags.tick(1, today, 1))
        onNodeWithTag(SankalpaTags.tick(1, today, 1)).assertIsOn().performClick()
        assertEquals(
            listOf<Any>(
                SankalpaIntent.SetDone(vow, today, position = 2, isDone = true),
                SankalpaIntent.SetDone(vow, today, position = 1, isDone = false),
            ),
            sent,
        )
    }

    @Test
    fun keptToday_saysSo() = runComposeUiTest {
        show(list(active(vow.copy(done = vow.done + (today to setOf(0, 1, 2))))))
        assertListShows("Today: kept ✓")
        onNodeWithText("Done").assertDoesNotExist()
        onNodeWithTag(SankalpaTags.tick(1, today, 0)).assertIsOn()
        assertListShows("Show yesterday")
    }

    @Test
    fun unfinishedYesterday_canBeTicked() = runComposeUiTest {
        val yesterday = LocalDate(2026, 12, 11)
        val missed = vow.copy(done = vow.done - yesterday)
        var shown by mutableStateOf(missed)
        setContent { SankalpaScreen(list(active(shown)), sent::add, {}, {}) }
        onNodeWithTag(SankalpaTags.tick(1, yesterday, 0)).assertDoesNotExist()
        assertListShows("Yesterday isn't finished")
        onNodeWithText("Yesterday isn't finished").performClick()
        assertListShows("Yesterday")
        scrollTo(SankalpaTags.tick(1, yesterday, 0))
        onNodeWithTag(SankalpaTags.tick(1, yesterday, 0)).assertIsOff().performClick()
        assertEquals(listOf<Any>(SankalpaIntent.SetDone(missed, yesterday, position = 0, isDone = true)), sent)

        shown = vow
        assertListShows("Yesterday: kept ✓")
        scrollTo(SankalpaTags.YESTERDAY)
        onNodeWithText("Hide yesterday").performClick()
        onNodeWithTag(SankalpaTags.tick(1, yesterday, 0)).assertDoesNotExist()
        onNodeWithText("Show yesterday").assertExists()
    }

    @Test
    fun firstDay_hasNoYesterday() = runComposeUiTest {
        show(list(active(vow.copy(done = emptyMap()), today = start)))
        onNodeWithTag(SankalpaTags.YESTERDAY).assertDoesNotExist()
        onNodeWithTag(SankalpaTags.tick(1, start, 0)).assertExists()
    }

    @Test
    fun dayAfterTheLast_hasOnlyYesterday() = runComposeUiTest {
        show(list(active(vow.copy(length = 11, done = vow.done - LocalDate(2026, 12, 11)))))
        onNodeWithText("Nothing to tick today.").assertExists()
        onNodeWithText("Yesterday isn't finished").assertExists()
    }

    @Test
    fun activeVow_isOneRowUntilItIsOpened() = runComposeUiTest {
        show(list(active()))
        open(SankalpaTab.SANKALPAS)
        assertListShows("Day 12 of 40")
        onNodeWithTag(SankalpaTags.NEW_FIRST).assertDoesNotExist()
        onNodeWithText("For my family's health").assertDoesNotExist()
        onNodeWithTag(SankalpaTags.END_PREFIX + 1).assertDoesNotExist()
        tapHeader(1)
        assertListShows("For my family's health")
        assertListShows("• No sweets")
        assertListShows("Kept: 10 · Missed: 1")
        assertListShows("Last day: 9 Jan 2027")
        // Ticking is in Today.
        onNodeWithTag(SankalpaTags.tick(1, today, 0)).assertDoesNotExist()
        // It is still open after a look at another tab.
        open(SankalpaTab.TODAY)
        open(SankalpaTab.SANKALPAS)
        assertListShows("For my family's health")
        tapHeader(1)
        onNodeWithText("For my family's health").assertDoesNotExist()
    }

    @Test
    fun finishedVow_canStillBeUntickedAndSaysWhatComesNext() = runComposeUiTest {
        show(list(active(vow.copy(length = 1, done = mapOf(start to setOf(0, 1, 2))), today = start)))
        onNodeWithTag(SankalpaTags.tick(1, start, 0)).assertIsOn()
        open(SankalpaTab.SANKALPAS)
        assertListShows("All done 🙏 This moves to History the next time you open this page.")
    }

    @Test
    fun restartingVow_showsItsRuleAndRestarts() = runComposeUiTest {
        show(list(active(vow.copy(restartOnMiss = true))))
        open(SankalpaTab.SANKALPAS)
        tapHeader(1)
        assertListShows("Day 7 of 40")
        assertListShows("Started again: 1")
        assertListShows("A missed day starts it again from day 1.")
    }

    @Test
    fun endingEarly_isInTheOpenCard() = runComposeUiTest {
        show(list(active()))
        open(SankalpaTab.SANKALPAS)
        tapHeader(1)
        scrollTo(SankalpaTags.END_PREFIX + 1)
        onNodeWithTag(SankalpaTags.END_PREFIX + 1).performClick()
        assertEquals(listOf<Any>(SankalpaIntent.End(1)), sent)
    }

    @Test
    fun endedOrRemoved_offersUndo() = runComposeUiTest {
        var state by mutableStateOf(list().copy(undo = VowUndo(vow, isRemoved = false)))
        setContent { SankalpaScreen(state, sent::add, {}, {}) }
        onNodeWithText("Sankalpa ended").assertExists()
        state = list().copy(undo = VowUndo(completed.copy(status = VowStatus.ENDED), isRemoved = true))
        onNodeWithText("Sankalpa removed").assertExists()
        onNodeWithText("Sankalpa ended").assertDoesNotExist()
        state = list().copy(undo = VowUndo(completed, isRemoved = true))
        onNodeWithText("Sankalpa and its lamp removed").assertExists()
        assertTrue(sent.isEmpty())
        onNodeWithText("Undo").performClick()
        waitForIdle()
        assertEquals(listOf<Any>(SankalpaIntent.Undo), sent)
    }

    @Test
    fun undoMessage_goesAwayByItself() = runComposeUiTest {
        show(list().copy(undo = VowUndo(vow, isRemoved = false)))
        onNodeWithText("Sankalpa ended").assertExists()
        mainClock.advanceTimeBy(15_000)
        waitForIdle()
        assertEquals(listOf<Any>(SankalpaIntent.ClearUndo), sent)
    }

    @Test
    fun completedVow_isSharedWithoutItsIntention() = runComposeUiTest {
        show(list(closed = listOf(completed)))
        open(SankalpaTab.HISTORY)
        assertListShows("Complete ✓")
        assertListShows("1 Dec 2026 to 9 Jan 2027")
        onNodeWithText("• Light the lamp").assertDoesNotExist()
        tapHeader(2)
        assertListShows("Every day for 40 days:")
        assertListShows("• Light the lamp")
        assertListShows("Kept: 39 · Missed: 1")
        scrollTo(SankalpaTags.SHARE_PREFIX + 2)
        onNodeWithTag(SankalpaTags.SHARE_PREFIX + 2).performClick()
        val chooser = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        val send = checkNotNull(chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java))
        val text = checkNotNull(send.getStringExtra(Intent.EXTRA_TEXT))
        assertEquals(
            "🙏 Sankalpa complete: Morning practice, for 40 days. Days kept: 39 of 40.",
            text,
        )
        assertFalse("family" in text || "lamp" in text)
    }

    @Test
    fun endedVow_canOnlyBeRemoved() = runComposeUiTest {
        show(list(closed = listOf(completed.copy(status = VowStatus.ENDED))))
        open(SankalpaTab.HISTORY)
        assertListShows("Ended")
        assertListShows("1 Dec 2026 to 9 Jan 2027")
        tapHeader(2)
        onNodeWithTag(SankalpaTags.SHARE_PREFIX + 2).assertDoesNotExist()
        scrollTo(SankalpaTags.REMOVE_PREFIX + 2)
        onNodeWithTag(SankalpaTags.REMOVE_PREFIX + 2).performClick()
        assertEquals(listOf<Any>(SankalpaIntent.Remove(2)), sent)
    }

    @Test
    fun failedWrite_showsAMessage() = runComposeUiTest {
        show(list().copy(hasError = true))
        onNodeWithText("Couldn't save — please try again.").assertExists()
    }

    // --- The new sankalpa page ---

    private val form = NewVowState(name = "Morning", actions = listOf("Lamp", ""))

    @Test
    fun form_sendsEachChoice() = runComposeUiTest {
        // Keeps typed text, as the ViewModel does; a field given its old text again would report that too.
        var state by mutableStateOf(form)
        setContent {
            NewVowScreen(
                state,
                onIntent = {
                    sent += it
                    if (it is NewVowIntent.ChangeName) state = state.copy(name = it.text)
                    if (it is NewVowIntent.ChangeAction) state = state.copy(actions = listOf("Lamp", it.text))
                    if (it is NewVowIntent.ChangeLength) state = state.copy(length = it.text)
                    if (it is NewVowIntent.ChangeIntention) state = state.copy(intention = it.text)
                },
                onBack = {},
                today = today,
            )
        }
        onNodeWithTag(SankalpaTags.NAME).performScrollTo().performTextReplacement("Evening")
        onNodeWithTag(SankalpaTags.INTENTION).performScrollTo().performTextReplacement("Peace")
        onNodeWithTag(SankalpaTags.ACTIONS).performScrollTo().performClick()
        onNodeWithTag(SankalpaTags.ACTION_PREFIX + 1).performScrollTo().performTextReplacement("Shloka")
        onNodeWithTag(SankalpaTags.ADD_ACTION).performClick()
        onNodeWithContentDescription("Remove action 1").performScrollTo().performClick()
        onNodeWithTag(SankalpaTags.PART_DONE).performClick()
        onNodeWithTag(SankalpaTags.RHYTHM).performScrollTo().performClick()
        onNodeWithTag(SankalpaTags.LENGTH_PREFIX + 21).assertIsSelected()
        onNodeWithTag(SankalpaTags.LENGTH_PREFIX + 40).performScrollTo().performClick()
        onNodeWithTag(SankalpaTags.LENGTH).performScrollTo().performTextReplacement("33")
        onNodeWithTag(SankalpaTags.RESTART).performScrollTo().assertIsOff().performClick()
        onNodeWithTag(SankalpaTags.PART_DONE).performClick()
        onNodeWithTag(SankalpaTags.BEGIN).assertIsEnabled().performClick()
        assertEquals(
            listOf<Any>(
                NewVowIntent.ChangeName("Evening"),
                NewVowIntent.ChangeIntention("Peace"),
                NewVowIntent.ChangeAction(1, "Shloka"),
                NewVowIntent.AddAction,
                NewVowIntent.RemoveAction(0),
                NewVowIntent.ChangeLength("40"),
                NewVowIntent.ChangeLength("33"),
                NewVowIntent.SetRestartOnMiss(true),
                NewVowIntent.Begin,
            ),
            sent,
        )
    }

    @Test
    fun form_limitsTheActions() = runComposeUiTest {
        var state by mutableStateOf(NewVowState())
        setContent { NewVowScreen(state, {}, {}, today) }
        onNodeWithTag(SankalpaTags.BEGIN).assertIsNotEnabled()
        onNodeWithTag(SankalpaTags.ACTIONS).performScrollTo().performClick()
        // The only one can't be removed.
        onNodeWithContentDescription("Remove action 1").assertDoesNotExist()
        state = form.copy(actions = List(MAX_VOW_ACTIONS) { "Lamp" })
        onNodeWithContentDescription("Remove action 10").assertExists()
        onNodeWithTag(SankalpaTags.ADD_ACTION).assertDoesNotExist()
    }

    @Test
    fun form_explainsWhatIsWrong() = runComposeUiTest {
        var state by mutableStateOf(form.copy(length = "366"))
        setContent { NewVowScreen(state, {}, {}, today) }
        // Also before that part is opened.
        onNodeWithText("Not filled in yet").assertExists()
        onNodeWithTag(SankalpaTags.RHYTHM).performScrollTo().performClick()
        onNodeWithText("Enter a number from 1 to 365.").assertExists()
        onNodeWithTag(SankalpaTags.PART_DONE).performClick()
        onNodeWithTag(SankalpaTags.BEGIN).assertIsNotEnabled()
        state = form.copy(hasError = true)
        onNodeWithText("Couldn't save — please try again.").assertExists()
        onNodeWithTag(SankalpaTags.BEGIN).assertIsEnabled()
    }
}
