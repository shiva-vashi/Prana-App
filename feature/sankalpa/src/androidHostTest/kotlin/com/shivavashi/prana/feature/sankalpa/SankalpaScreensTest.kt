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
import com.shivavashi.prana.model.VowStatus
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
        lengthDays = 40,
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
        keptDays = 39,
        missedDays = 1,
    )

    private fun active(vow: Vow = this.vow, today: LocalDate = this.today) =
        ActiveVow(vow, vowProgress(vow, today), today)

    private fun ComposeUiTest.show(state: SankalpaState) = setContent {
        SankalpaScreen(state, sent::add, onNewVow = { sent += "new" }, onBack = { sent += "back" })
    }

    private fun list(vararg active: ActiveVow, closed: List<Vow> = emptyList()) =
        SankalpaState(active.toList(), closed, isLoading = false)

    @Test
    fun openedForOneVow_thePageScrollsToIt() = runComposeUiTest {
        val vows = (1L..6L).map { id -> vow.copy(id = id).let { ActiveVow(it, vowProgress(it, today), today) } }
        setContent {
            SankalpaScreen(list(*vows.toTypedArray()), sent::add, {}, {}, shownVowId = 5)
        }
        onNodeWithTag(SankalpaTags.HEADER_PREFIX + 5).assertExists()
        onNodeWithTag(SankalpaTags.HEADER_PREFIX + 1).assertDoesNotExist()
    }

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
        onNodeWithTag(SankalpaTags.NEW_FIRST).performClick()
        onNodeWithTag(SankalpaTags.NEW).performClick()
        onNodeWithContentDescription("Back").performClick()
        assertEquals(listOf<Any>("new", "new", "back"), sent)
    }

    @Test
    fun activeVow_showsDayActionsAndResult() = runComposeUiTest {
        show(list(active()))
        assertListShows("Day 12 of 40")
        assertListShows("Today")
        onNodeWithTag(SankalpaTags.NEW_FIRST).assertDoesNotExist()
        onNodeWithText("For my family's health").assertDoesNotExist()
        onNodeWithTag(SankalpaTags.END_PREFIX + 1).assertDoesNotExist()
        tapHeader(1)
        assertListShows("For my family's health")
        assertListShows("Kept: 10 · Missed: 1")
        assertListShows("Last day: 9 Jan 2027")
        scrollTo(SankalpaTags.tick(1, today, 1))
        onNodeWithTag(SankalpaTags.tick(1, today, 1)).assertIsOn().performClick()
        onNodeWithTag(SankalpaTags.tick(1, today, 2)).assertIsOff().performClick()
        assertEquals(
            listOf<Any>(
                SankalpaIntent.SetDone(vow, today, position = 1, isDone = false),
                SankalpaIntent.SetDone(vow, today, position = 2, isDone = true),
            ),
            sent,
        )
    }

    @Test
    fun keptToday_isOneRowUntilItIsOpened() = runComposeUiTest {
        show(list(active(vow.copy(done = vow.done + (today to setOf(0, 1, 2))))))
        assertListShows("Day 12 of 40 · Today: kept ✓")
        onNodeWithTag(SankalpaTags.tick(1, today, 0)).assertDoesNotExist()
        onNodeWithTag(SankalpaTags.YESTERDAY_PREFIX + 1).assertDoesNotExist()
        tapHeader(1)
        onNodeWithTag(SankalpaTags.tick(1, today, 0)).assertIsOn()
        assertListShows("Today: kept ✓")
        assertListShows("Show yesterday")
        tapHeader(1)
        onNodeWithTag(SankalpaTags.tick(1, today, 0)).assertDoesNotExist()
    }

    @Test
    fun unfinishedYesterday_showsInTheShortCardAndCanBeTicked() = runComposeUiTest {
        val yesterday = LocalDate(2026, 12, 11)
        val missed = vow.copy(done = vow.done - yesterday)
        var shown by mutableStateOf(missed)
        setContent { SankalpaScreen(list(active(shown)), sent::add, {}, {}) }
        onNodeWithTag(SankalpaTags.tick(1, yesterday, 0)).assertDoesNotExist()
        onNodeWithText("Yesterday isn't finished").performClick()
        scrollTo(SankalpaTags.tick(1, yesterday, 0))
        onNodeWithTag(SankalpaTags.tick(1, yesterday, 0)).assertIsOff().performClick()
        assertEquals(listOf<Any>(SankalpaIntent.SetDone(missed, yesterday, position = 0, isDone = true)), sent)

        // Its last tick doesn't take it away; hiding it does.
        shown = vow
        assertListShows("Yesterday: kept ✓")
        scrollTo(SankalpaTags.YESTERDAY_PREFIX + 1)
        onNodeWithText("Hide yesterday").performClick()
        onNodeWithTag(SankalpaTags.tick(1, yesterday, 0)).assertDoesNotExist()
        onNodeWithTag(SankalpaTags.YESTERDAY_PREFIX + 1).assertDoesNotExist()
    }

    @Test
    fun firstDay_hasNoYesterday() = runComposeUiTest {
        show(list(active(vow.copy(done = emptyMap()), today = start)))
        onNodeWithTag(SankalpaTags.YESTERDAY_PREFIX + 1).assertDoesNotExist()
        onNodeWithTag(SankalpaTags.tick(1, start, 0)).assertExists()
    }

    @Test
    fun finishedVow_canStillBeUntickedAndSaysWhatComesNext() = runComposeUiTest {
        show(list(active(vow.copy(lengthDays = 1, done = mapOf(start to setOf(0, 1, 2))), today = start)))
        assertListShows("Every day is done 🙏 This moves to Past the next time you open this page.")
        tapHeader(1)
        onNodeWithTag(SankalpaTags.tick(1, start, 0)).assertIsOn()
    }

    @Test
    fun restartingVow_showsItsRuleAndRestarts() = runComposeUiTest {
        show(list(active(vow.copy(restartOnMiss = true))))
        assertListShows("Day 7 of 40")
        tapHeader(1)
        assertListShows("Started again: 1")
        assertListShows("A missed day starts it again from day 1.")
    }

    @Test
    fun endingEarly_isInTheOpenCard() = runComposeUiTest {
        show(list(active()))
        tapHeader(1)
        scrollTo(SankalpaTags.END_PREFIX + 1)
        onNodeWithTag(SankalpaTags.END_PREFIX + 1).performClick()
        assertEquals(listOf<Any>(SankalpaIntent.End(1)), sent)
    }

    @Test
    fun endedOrRemoved_offersUndo() = runComposeUiTest {
        var state by mutableStateOf(list().copy(undo = VowUndo(vow)))
        setContent { SankalpaScreen(state, sent::add, {}, {}) }
        onNodeWithText("Sankalpa ended").assertExists()
        state = list().copy(undo = VowUndo(completed.copy(status = VowStatus.ENDED)))
        onNodeWithText("Sankalpa removed").assertExists()
        onNodeWithText("Sankalpa ended").assertDoesNotExist()
        state = list().copy(undo = VowUndo(completed))
        onNodeWithText("Sankalpa and its lamp removed").assertExists()
        assertTrue(sent.isEmpty())
        onNodeWithText("Undo").performClick()
        waitForIdle()
        assertEquals(listOf<Any>(SankalpaIntent.Undo), sent)
    }

    @Test
    fun undoMessage_goesAwayByItself() = runComposeUiTest {
        show(list().copy(undo = VowUndo(vow)))
        onNodeWithText("Sankalpa ended").assertExists()
        mainClock.advanceTimeBy(15_000)
        waitForIdle()
        assertEquals(listOf<Any>(SankalpaIntent.ClearUndo), sent)
    }

    @Test
    fun completedVow_isSharedWithoutItsIntention() = runComposeUiTest {
        show(list(closed = listOf(completed)))
        assertListShows("Sankalpa complete 🙏 · 1 Dec 2026 to 9 Jan 2027")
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
        assertListShows("Ended · 1 Dec 2026 to 9 Jan 2027")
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
            )
        }
        onNodeWithTag(SankalpaTags.LENGTH_PREFIX + 21).assertIsSelected()
        onNodeWithTag(SankalpaTags.NAME).performScrollTo().performTextReplacement("Evening")
        onNodeWithTag(SankalpaTags.ACTION_PREFIX + 1).performScrollTo().performTextReplacement("Shloka")
        onNodeWithTag(SankalpaTags.ADD_ACTION).performScrollTo().performClick()
        onNodeWithContentDescription("Remove action 1").performScrollTo().performClick()
        onNodeWithTag(SankalpaTags.LENGTH_PREFIX + 40).performScrollTo().performClick()
        onNodeWithTag(SankalpaTags.LENGTH).performScrollTo().performTextReplacement("33")
        onNodeWithTag(SankalpaTags.INTENTION).performScrollTo().performTextReplacement("Peace")
        onNodeWithTag(SankalpaTags.RESTART).performScrollTo().assertIsOff().performClick()
        onNodeWithTag(SankalpaTags.BEGIN).assertIsEnabled().performClick()
        assertEquals(
            listOf<Any>(
                NewVowIntent.ChangeName("Evening"),
                NewVowIntent.ChangeAction(1, "Shloka"),
                NewVowIntent.AddAction,
                NewVowIntent.RemoveAction(0),
                NewVowIntent.ChangeLength("40"),
                NewVowIntent.ChangeLength("33"),
                NewVowIntent.ChangeIntention("Peace"),
                NewVowIntent.SetRestartOnMiss(true),
                NewVowIntent.Begin,
            ),
            sent,
        )
    }

    @Test
    fun form_limitsTheActions() = runComposeUiTest {
        var state by mutableStateOf(NewVowState())
        setContent { NewVowScreen(state, {}, {}) }
        onNodeWithTag(SankalpaTags.BEGIN).assertIsNotEnabled()
        // The only one can't be removed.
        onNodeWithContentDescription("Remove action 1").assertDoesNotExist()
        state = form.copy(actions = List(MAX_VOW_ACTIONS) { "Lamp" })
        onNodeWithContentDescription("Remove action 10").assertExists()
        onNodeWithTag(SankalpaTags.ADD_ACTION).assertDoesNotExist()
    }

    @Test
    fun form_explainsWhatIsWrong() = runComposeUiTest {
        var state by mutableStateOf(form.copy(length = "366"))
        setContent { NewVowScreen(state, {}, {}) }
        onNodeWithText("Enter a number from 1 to 365.").assertExists()
        onNodeWithTag(SankalpaTags.BEGIN).assertIsNotEnabled()
        state = form.copy(hasError = true)
        onNodeWithText("Couldn't save — please try again.").assertExists()
        onNodeWithTag(SankalpaTags.BEGIN).assertIsEnabled()
    }
}
