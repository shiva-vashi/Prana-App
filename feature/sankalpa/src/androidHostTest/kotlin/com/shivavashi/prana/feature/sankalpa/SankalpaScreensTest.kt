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
import com.shivavashi.prana.domain.usecase.VowDays
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.GroupProgress
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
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
import kotlin.time.Instant

/** What the two pages show and send. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class SankalpaScreensTest {

    private val sent = mutableListOf<Any>()
    private val start = LocalDate(2026, 12, 1)
    private val today = LocalDate(2026, 12, 12)
    private val count = Count(1, "Gayatri", done = 1_000, goal = null, startedAt = Instant.fromEpochMilliseconds(0))
    private val vow = Vow(1, 1, "Gayatri", "For my family's health", 108, 40, start, restartOnMiss = false)

    /** Day 12: day 5 was missed, and today has 54. */
    private val amounts = (0..11).associate {
        start.plus(it, DateTimeUnit.DAY) to if (it == 4) {
            0
        } else if (it == 11) {
            54
        } else {
            108
        }
    }
    private val completed = vow.copy(
        id = 2,
        status = VowStatus.COMPLETED,
        closedDay = LocalDate(2027, 1, 9),
        keptDays = 39,
        missedDays = 1,
    )

    private fun active(vow: Vow = this.vow, count: Count? = this.count) =
        VowDays(vow, count, amounts).let { ActiveVow(it, it.progress(today)) }

    private fun ComposeUiTest.show(state: SankalpaState) = setContent {
        SankalpaScreen(state, sent::add, { sent += "new" }, { sent += it }, { sent += "group $it" }) { sent += "back" }
    }

    private fun list(vararg active: ActiveVow, closed: List<VowDays> = emptyList()) =
        SankalpaState(active.toList(), closed, isLoading = false)

    private fun ComposeUiTest.scrollTo(tag: String) =
        onNodeWithTag(SankalpaTags.LIST).performScrollToNode(hasTestTag(tag))

    private fun ComposeUiTest.assertListShows(text: String) =
        onNodeWithTag(SankalpaTags.LIST).performScrollToNode(hasText(text))

    @Test
    fun empty_explainsAndOffersANewOne() = runComposeUiTest {
        show(list())
        onNodeWithText("A sankalpa is a vow", substring = true).assertExists()
        onNodeWithTag(SankalpaTags.NEW).performClick()
        onNodeWithContentDescription("Back").performClick()
        assertEquals(listOf<Any>("new", "back"), sent)
    }

    @Test
    fun activeVow_showsDayTodayAndResult() = runComposeUiTest {
        show(list(active()))
        assertListShows("For my family's health")
        assertListShows("Day 12 of 40")
        assertListShows("Today: 54 / 108")
        assertListShows("Kept: 10 · Missed: 1")
        assertListShows("Last day: 9 Jan 2027")
        scrollTo(SankalpaTags.COUNT_PREFIX + 1)
        onNodeWithTag(SankalpaTags.COUNT_PREFIX + 1).performClick()
        assertEquals(listOf<Any>(1L), sent)
    }

    @Test
    fun keptToday_saysSo() = runComposeUiTest {
        show(list(active(vow.copy(dailyAmount = 54))))
        assertListShows("Today: 54 / 54, kept ✓")
    }

    @Test
    fun restartingVow_showsItsRuleAndRestarts() = runComposeUiTest {
        show(list(active(vow.copy(restartOnMiss = true))))
        assertListShows("Day 7 of 40")
        assertListShows("Started again: 1")
        assertListShows("A missed day starts it again from day 1.")
    }

    @Test
    fun deletedOrLockedCount_explainsAndCannotBeOpened() = runComposeUiTest {
        var count by mutableStateOf<Count?>(null)
        setContent { SankalpaScreen(list(active(count = count)), {}, {}, {}, {}, {}) }
        assertListShows("Gayatri")
        onNodeWithTag(SankalpaTags.LIST).performScrollToNode(hasText("This count was deleted", substring = true))
        onNodeWithTag(SankalpaTags.COUNT_PREFIX + 1).assertDoesNotExist()
        count = this@SankalpaScreensTest.count.copy(completedAt = Instant.fromEpochMilliseconds(1))
        waitForIdle()
        onNodeWithTag(SankalpaTags.LIST).performScrollToNode(hasText("is locked", substring = true))
        onNodeWithTag(SankalpaTags.COUNT_PREFIX + 1).assertDoesNotExist()
    }

    @Test
    fun endingEarly_needsConfirming() = runComposeUiTest {
        val vow = active()
        show(list(vow))
        scrollTo(SankalpaTags.END_PREFIX + 1)
        onNodeWithTag(SankalpaTags.END_PREFIX + 1).performClick()
        onNodeWithText("Cancel").performClick()
        assertTrue(sent.isEmpty())
        onNodeWithTag(SankalpaTags.END_PREFIX + 1).performClick()
        onNodeWithTag(SankalpaTags.CONFIRM).performClick()
        assertEquals(listOf<Any>(SankalpaIntent.End(vow.item)), sent)
        onNodeWithTag(SankalpaTags.CONFIRM).assertDoesNotExist()
    }

    @Test
    fun completedVow_isSharedWithoutItsIntention() = runComposeUiTest {
        show(list(closed = listOf(VowDays(completed, count, emptyMap()))))
        assertListShows("Sankalpa complete 🙏")
        assertListShows("108 a day for 40 days")
        assertListShows("Kept: 39 · Missed: 1")
        assertListShows("1 Dec 2026 to 9 Jan 2027")
        scrollTo(SankalpaTags.SHARE_PREFIX + 2)
        onNodeWithTag(SankalpaTags.SHARE_PREFIX + 2).performClick()
        val chooser = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        val send = checkNotNull(chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java))
        val text = checkNotNull(send.getStringExtra(Intent.EXTRA_TEXT))
        assertEquals(
            "🙏 Sankalpa complete: Gayatri, 108 a day for 40 days. Days kept: 39 of 40.",
            text,
        )
        assertFalse("family" in text)
    }

    @Test
    fun endedVow_canOnlyBeRemoved() = runComposeUiTest {
        show(list(closed = listOf(VowDays(completed.copy(status = VowStatus.ENDED), null, emptyMap()))))
        assertListShows("Ended")
        onNodeWithTag(SankalpaTags.SHARE_PREFIX + 2).assertDoesNotExist()
        scrollTo(SankalpaTags.REMOVE_PREFIX + 2)
        onNodeWithTag(SankalpaTags.REMOVE_PREFIX + 2).performClick()
        onNodeWithTag(SankalpaTags.CONFIRM).performClick()
        assertEquals(listOf<Any>(SankalpaIntent.Remove(2)), sent)
    }

    @Test
    fun failedWrite_showsAMessage() = runComposeUiTest {
        show(list().copy(hasError = true))
        onNodeWithText("Couldn't save — please try again.").assertExists()
    }

    private val family = CountGroup(9, "Family", null, 1_000, null, Instant.fromEpochMilliseconds(0))

    private fun ofGroup(vararg members: Count) =
        VowDays(vow.copy(countId = 0, groupId = 9), null, amounts, family, members.toList())
            .let { ActiveVow(it, it.progress(today)) }

    @Test
    fun aGroupsVow_opensTheGroup() = runComposeUiTest {
        show(list(ofGroup(count.copy(completedAt = Instant.fromEpochMilliseconds(1)), count.copy(id = 2))))
        assertListShows("Family")
        assertListShows("A group: japa on any of its counts adds up.")
        scrollTo(SankalpaTags.COUNT_PREFIX + 1)
        onNodeWithTag(SankalpaTags.COUNT_PREFIX + 1).performClick()
        assertEquals(listOf<Any>("group 9"), sent)
    }

    @Test
    fun aGroupsVowThatCannotBeCounted_saysWhy() = runComposeUiTest {
        var active by mutableStateOf(ofGroup())
        setContent { SankalpaScreen(list(active), {}, {}, {}, {}, {}) }
        onNodeWithTag(SankalpaTags.LIST).performScrollToNode(hasText("This group has no counts", substring = true))
        onNodeWithTag(SankalpaTags.COUNT_PREFIX + 1).assertDoesNotExist()
        active = ofGroup(count.copy(completedAt = Instant.fromEpochMilliseconds(1)))
        waitForIdle()
        onNodeWithTag(SankalpaTags.LIST).performScrollToNode(hasText("Every count in this group", substring = true))
        onNodeWithTag(SankalpaTags.COUNT_PREFIX + 1).assertDoesNotExist()
    }

    // --- The new sankalpa page ---

    private fun ComposeUiTest.showForm(state: NewVowState) = setContent { NewVowScreen(state, sent::add) {} }

    private val form = NewVowState(counts = listOf(count, count.copy(id = 2, title = "Shiva")), isLoading = false)

    @Test
    fun form_sendsEachChoice() = runComposeUiTest {
        // Keeps typed text, as the ViewModel does; a field given its old text again would report that too.
        var state by mutableStateOf(form.copy(countId = 1))
        setContent {
            NewVowScreen(
                state,
                onIntent = {
                    sent += it
                    if (it is NewVowIntent.ChangeAmount) state = state.copy(amount = it.text)
                    if (it is NewVowIntent.ChangeLength) state = state.copy(length = it.text)
                    if (it is NewVowIntent.ChangeIntention) state = state.copy(intention = it.text)
                },
                onBack = {},
            )
        }
        onNodeWithTag(SankalpaTags.CHOICE_PREFIX + 1).assertIsSelected()
        onNodeWithTag(SankalpaTags.LENGTH_PREFIX + 21).assertIsSelected()
        onNodeWithTag(SankalpaTags.CHOICE_PREFIX + 2).performScrollTo().performClick()
        onNodeWithTag(SankalpaTags.AMOUNT).performScrollTo().performTextReplacement("27")
        onNodeWithTag(SankalpaTags.LENGTH_PREFIX + 40).performScrollTo().performClick()
        onNodeWithTag(SankalpaTags.LENGTH).performScrollTo().performTextReplacement("33")
        onNodeWithTag(SankalpaTags.INTENTION).performScrollTo().performTextReplacement("Peace")
        onNodeWithTag(SankalpaTags.RESTART).performScrollTo().assertIsOff().performClick()
        onNodeWithTag(SankalpaTags.BEGIN).assertIsEnabled().performClick()
        assertEquals(
            listOf<Any>(
                NewVowIntent.ChooseCount(2),
                NewVowIntent.ChangeAmount("27"),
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
    fun form_withoutCountsSaysWhatToDo() = runComposeUiTest {
        showForm(NewVowState(isLoading = false))
        onNodeWithText("Make a count on the Japa page first.", substring = true).assertExists()
        onNodeWithTag(SankalpaTags.BEGIN).assertDoesNotExist()
    }

    @Test
    fun form_explainsWhatIsWrong() = runComposeUiTest {
        var state by mutableStateOf(form.copy(amount = ""))
        setContent { NewVowScreen(state, {}, {}) }
        onNodeWithText("Enter a number from 1 to 100,000.").assertExists()
        onNodeWithTag(SankalpaTags.BEGIN).assertIsNotEnabled()
        state = form.copy(countId = 1, length = "366")
        onNodeWithText("Enter a number from 1 to 365.").assertExists()
        onNodeWithTag(SankalpaTags.BEGIN).assertIsNotEnabled()
        state = form.copy(counts = listOf(count.copy(goal = 1_500)), countId = 1)
        onNodeWithText("This count locks at its goal, 500 japa from now", substring = true).assertExists()
        onNodeWithTag(SankalpaTags.BEGIN).assertIsNotEnabled()
        state = form.copy(countId = 1, hasError = true)
        onNodeWithText("Couldn't save — please try again.").assertExists()
    }

    @Test
    fun form_offersGroupsAndExplainsTheirGoals() = runComposeUiTest {
        val withGoal = count.copy(goal = 1_500)
        val groups = listOf(GroupProgress(family, listOf(withGoal, withGoal.copy(id = 2)), done = 0, daysLeft = null))
        showForm(form.copy(groups = groups, groupId = 9))
        onNodeWithText("Or a group, where all its counts add up").performScrollTo().assertExists()
        onNodeWithTag(SankalpaTags.GROUP_CHOICE_PREFIX + 9).performScrollTo().assertIsSelected().performClick()
        onNodeWithText("The counts in this group lock at their goals, 1,000 japa from now", substring = true)
            .assertExists()
        assertEquals(listOf<Any>(NewVowIntent.ChooseGroup(9)), sent)
    }
}
