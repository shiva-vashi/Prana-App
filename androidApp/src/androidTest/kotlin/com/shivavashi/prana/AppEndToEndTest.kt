package com.shivavashi.prana

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shivavashi.prana.feature.breath.BreathTags
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.more.MoreTags
import com.shivavashi.prana.feature.counter.reminder.ReminderTags
import com.shivavashi.prana.feature.lotus.LotusTags
import com.shivavashi.prana.feature.widget.WidgetTags
import com.shivavashi.prana.home.HomeTags
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end walk-through of the installed debug app on a device or emulator.
 * The app opens on Home; each test starts by tapping the Japa tile.
 *
 * Every test starts from an empty install: the test orchestrator runs each test
 * in its own process with `clearPackageData`, so nothing depends on earlier data.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class AppEndToEndTest {

    @get:Rule
    val rule: AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity> =
        createAndroidComposeRule<MainActivity>()

    private fun waitForTag(tag: String) = rule.waitUntilAtLeastOneExists(hasTestTag(tag), TIMEOUT)

    @Before
    fun openJapa() {
        waitForTag(HomeTags.TILE_PREFIX + "japa")
        rule.onNodeWithTag(HomeTags.TILE_PREFIX + "japa").performClick()
    }

    private fun waitForText(text: String, substring: Boolean = false) =
        rule.waitUntilAtLeastOneExists(hasText(text, substring = substring), TIMEOUT)

    private fun waitForDescription(description: String) =
        rule.waitUntilAtLeastOneExists(hasContentDescription(description), TIMEOUT)

    private fun text(text: String): SemanticsNodeInteraction {
        waitForText(text)
        return rule.onNodeWithText(text)
    }

    /** An item in an open dropdown menu (a popup), not same-named text behind it. */
    private fun menuItem(label: String): SemanticsNodeInteraction {
        val matcher = hasText(label) and hasAnyAncestor(isPopup())
        rule.waitUntilAtLeastOneExists(matcher, TIMEOUT)
        return rule.onNode(matcher)
    }

    /** Add → New count, then back to the list. Expected: one row with a menu. */
    private fun createCountAndReturn() {
        waitForTag(TestTags.NEW_COUNT)
        rule.onNodeWithTag(TestTags.NEW_COUNT).performClick()
        text("New count").performClick()
        waitForTag(TestTags.BIG_BUTTON)
        rule.onNodeWithTag(TestTags.BACK).performClick()
        waitForTag(TestTags.ROW_MENU)
    }

    private fun createGroup(name: String, target: String) {
        waitForTag(TestTags.NEW_COUNT)
        rule.onNodeWithTag(TestTags.NEW_COUNT).performClick()
        waitForTag(TestTags.NEW_GROUP)
        rule.onNodeWithTag(TestTags.NEW_GROUP).performClick()
        waitForTag(TestTags.GROUP_NAME)
        rule.onNodeWithTag(TestTags.GROUP_NAME).performTextReplacement(name)
        rule.onNodeWithTag(TestTags.GROUP_TARGET).performTextReplacement(target)
        rule.onNodeWithTag(TestTags.CONFIRM).performClick()
    }

    @Test
    fun listScreen_showsToolbarOnEmptyInstall() {
        // Expected: an empty install shows the empty state, not a list.
        waitForText("No counts yet.", substring = true)
        rule.onNodeWithTag(TestTags.LIST).assertDoesNotExist()
        // Expected: Add, Settings and More are on screen.
        rule.onNodeWithTag(TestTags.NEW_COUNT).assertIsDisplayed()
        rule.onNodeWithTag(TestTags.SETTINGS).assertIsDisplayed()
        rule.onNodeWithTag(TestTags.MORE).assertIsDisplayed()

        // Expected: once a count exists, the list and its Sort control appear.
        createCountAndReturn()
        rule.onNodeWithTag(TestTags.LIST).assertIsDisplayed()
        rule.onNodeWithTag(TestTags.SORT).assertIsDisplayed()
    }

    @Test
    fun newCount_startsAtZeroAndIncrementsToOne() {
        waitForTag(TestTags.NEW_COUNT)
        rule.onNodeWithTag(TestTags.NEW_COUNT).performClick()
        text("New count").performClick()
        waitForTag(TestTags.BIG_BUTTON)
        // Expected: a new count starts at 0 and one tap makes it 1.
        rule.onNodeWithTag(TestTags.COUNT).assertTextEquals("0")
        rule.onNodeWithTag(TestTags.BIG_BUTTON).performClick()
        rule.waitUntilAtLeastOneExists(hasTestTag(TestTags.COUNT) and hasText("1"), TIMEOUT)
        rule.onNodeWithTag(TestTags.COUNT).assertTextEquals("1")
        // Expected: back on the list, the new count is there.
        rule.onNodeWithTag(TestTags.BACK).performClick()
        waitForTag(TestTags.ROW_MENU)
    }

    @Test
    fun counter_countsMalasAndShowsInsights() {
        waitForTag(TestTags.NEW_COUNT)
        rule.onNodeWithTag(TestTags.NEW_COUNT).performClick()
        text("New count").performClick()
        waitForTag(TestTags.BIG_BUTTON)
        // Tap the number and type a total one bead short of a mala.
        rule.onNodeWithTag(TestTags.COUNT).performClick()
        waitForTag(TestTags.DONE_FIELD)
        rule.onNodeWithTag(TestTags.DONE_FIELD).performTextReplacement("107")
        rule.onNodeWithTag(TestTags.CONFIRM).performClick()
        waitForText("0 malas · 107 / 108")
        // Expected: one more tap completes the first mala.
        rule.onNodeWithTag(TestTags.BIG_BUTTON).performClick()
        waitForText("1 mala · 0 / 108")

        // Expected: Insights shows the streaks of a count with japa today.
        rule.onNodeWithContentDescription("Insights").performClick()
        waitForTag(TestTags.INSIGHTS)
        text("Current streak").assertIsDisplayed()
        rule.waitUntil(TIMEOUT) {
            // The current and the longest streak.
            rule.onAllNodesWithText("1 day").fetchSemanticsNodes().size == 2
        }
        rule.onNodeWithContentDescription("Back").performClick()
        waitForTag(TestTags.BIG_BUTTON)
    }

    @Test
    fun eyesClosed_countsWithGesturesAndLeavesWithoutLeavingTheCounter() {
        waitForTag(TestTags.NEW_COUNT)
        rule.onNodeWithTag(TestTags.NEW_COUNT).performClick()
        text("New count").performClick()
        waitForTag(TestTags.EYES_CLOSED_OPEN)
        rule.onNodeWithTag(TestTags.EYES_CLOSED_OPEN).performClick()
        waitForTag(TestTags.EYES_CLOSED)
        // Expected: two taps and a swipe left make 1.
        val screen = rule.onNodeWithTag(TestTags.EYES_CLOSED)
        repeat(2) { screen.performTouchInput { click() } }
        waitForDescription("Counting with eyes closed. 2 done.")
        screen.performTouchInput { swipeLeft() }
        waitForDescription("Counting with eyes closed. 1 done.")
        // Expected: holding goes back to the normal counter, with the same total.
        screen.performTouchInput { longClick(durationMillis = 1_200) }
        waitForTag(TestTags.BIG_BUTTON)
        rule.onNodeWithTag(TestTags.COUNT).assertTextEquals("1")

        // Expected: system back also stops at the normal counter.
        rule.onNodeWithTag(TestTags.EYES_CLOSED_OPEN).performClick()
        waitForTag(TestTags.EYES_CLOSED)
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        waitForTag(TestTags.BIG_BUTTON)
    }

    @Test
    fun counterSettings_opensDialogAndCancels() {
        waitForTag(TestTags.NEW_COUNT)
        rule.onNodeWithTag(TestTags.NEW_COUNT).performClick()
        text("New count").performClick()
        // Not SETTINGS: the list has that tag too, and can still be on screen here.
        waitForTag(TestTags.BIG_BUTTON)
        rule.onNodeWithTag(TestTags.SETTINGS).performClick()
        // Expected: the per-count dialog with goal, view, sound and haptics choices.
        waitForTag(TestTags.OPEN_GROUPS)
        text("Goal (empty = none)").assertExists()
        text("Click sound").assertExists()
        text("Haptics").assertExists()
        text("Cancel").performClick()
        // Expected: dialog closed, counter still showing.
        rule.waitUntilDoesNotExist(hasTestTag(TestTags.OPEN_GROUPS), TIMEOUT)
        rule.onNodeWithTag(TestTags.BIG_BUTTON).assertIsDisplayed()
    }

    @Test
    fun rowMenu_deleteThenUndoRestoresCount() {
        createCountAndReturn()
        rule.onNodeWithTag(TestTags.ROW_MENU).performClick()
        // Expected: the row menu lists its actions.
        menuItem("Rename").assertIsDisplayed()
        menuItem("Reset to 0").assertIsDisplayed()
        menuItem("Delete").performClick()
        // A confirm dialog may come first; accept it if shown.
        rule.waitForIdle()
        rule.onAllNodesWithTag(TestTags.CONFIRM).fetchSemanticsNodes().let {
            if (it.isNotEmpty()) rule.onNodeWithTag(TestTags.CONFIRM).performClick()
        }
        // Expected: the row is gone and a "Deleted …" snackbar offers Undo.
        rule.waitUntilDoesNotExist(hasTestTag(TestTags.ROW_MENU), TIMEOUT)
        waitForText("Deleted", substring = true)
        text("Undo").performClick()
        // Expected: the count is back.
        waitForTag(TestTags.ROW_MENU)
    }

    @Test
    fun sortMenu_listsTheThreeOrders() {
        createCountAndReturn()
        waitForTag(TestTags.SORT)
        rule.onNodeWithTag(TestTags.SORT).performClick()
        // Expected: Japa count, Started date and Title.
        menuItem("Japa count").assertIsDisplayed()
        // Started date is the default sort, so it carries a direction arrow.
        menuItem("Started date  ↓").assertIsDisplayed()
        menuItem("Title").performClick()
        // Expected: the menu closes and the list stays.
        rule.waitUntilDoesNotExist(hasText("Started date", substring = true), TIMEOUT)
        rule.onNodeWithTag(TestTags.LIST).assertExists()
    }

    @Test
    fun globalSettings_showsDefaultsHintWithoutBackslash() {
        waitForTag(TestTags.SETTINGS)
        rule.onNodeWithTag(TestTags.SETTINGS).performClick()
        // Expected: the exact hint text — an escaped apostrophe would show "doesn\'t".
        text(DEFAULTS_HINT).assertTextEquals(DEFAULTS_HINT)
        check(DEFAULTS_HINT.none { it == '\\' })
        text("Click sound").assertExists()
        text("Haptics").assertExists()
    }

    @Test
    fun more_opensPrivacyAboutAndLicences() {
        waitForTag(TestTags.MORE)
        rule.onNodeWithTag(TestTags.MORE).performClick()
        waitForTag(MoreTags.LIST)

        // Expected: Privacy shows its policy text.
        openMorePage(MoreTags.PRIVACY)
        waitForTag(MoreTags.PRIVACY_TEXT)
        rule.onNodeWithContentDescription("Back").performClick()

        // Expected: About shows the tagline and a version.
        waitForTag(MoreTags.LIST)
        openMorePage(MoreTags.ABOUT)
        text("A simple, private japa counter.").assertIsDisplayed()
        rule.onNodeWithTag(MoreTags.VERSION).assertExists()
        rule.onNodeWithContentDescription("Back").performClick()

        // Expected: Licences thanks the open-source authors.
        waitForTag(MoreTags.LIST)
        rule.onNodeWithTag(MoreTags.LIST).performScrollToNode(hasText("Open-source licences"))
        text("Open-source licences").performClick()
        waitForText("is built with these open-source libraries", substring = true)
        rule.onNodeWithContentDescription("Back").performClick()

        // Expected: back to the list.
        waitForTag(MoreTags.LIST)
        rule.onNodeWithContentDescription("Back").performClick()
        waitForTag(TestTags.NEW_COUNT)
    }

    @Test
    fun more_opensDailyReminderSwitchedOff() {
        waitForTag(TestTags.MORE)
        rule.onNodeWithTag(TestTags.MORE).performClick()
        waitForTag(MoreTags.LIST)
        openMorePage(MoreTags.REMINDER)
        // Expected: off on a new install, at 6:00, with no warning about permissions.
        waitForTag(ReminderTags.SWITCH)
        rule.onNodeWithTag(ReminderTags.SWITCH).assertIsOff()
        rule.onNodeWithTag(ReminderTags.TIME).assertIsDisplayed()
        waitForText("6:00", substring = true)
        rule.onNodeWithTag(ReminderTags.WARNING).assertDoesNotExist()
        rule.onNodeWithContentDescription("Back").performClick()
        waitForTag(MoreTags.LIST)
    }

    /** Scrolls to a More row first: on a small screen it may be below the fold. */
    private fun openMorePage(row: String) {
        rule.onNodeWithTag(MoreTags.LIST).performScrollToNode(hasTestTag(row))
        rule.onNodeWithTag(row).performClick()
    }

    @Test
    fun group_target1000_showsProgressInsightsAndDeletesKeepingCounts() {
        createGroup("Japa group", "1000")
        // Expected: the card shows 0 of 1,000.
        text("0 / 1,000 japa").assertIsDisplayed()

        // Expected: the group menu lists Insights, Edit and Delete.
        waitForTag(TestTags.GROUP_MENU)
        rule.onAllNodesWithTag(TestTags.GROUP_MENU).onFirst().performClick()
        menuItem("Edit").assertIsDisplayed()
        menuItem("Insights").performClick()
        // Expected: Insights says nothing is done yet.
        text("0% done · 1,000 to go").assertIsDisplayed()
        rule.onNodeWithContentDescription("Back").performClick()

        waitForTag(TestTags.GROUP_MENU)
        rule.onAllNodesWithTag(TestTags.GROUP_MENU).onFirst().performClick()
        menuItem("Delete").performClick()
        // Expected: the delete dialog offers Keep counts.
        text("Keep counts").performClick()
        // Expected: the group card is gone.
        rule.waitUntilDoesNotExist(hasText("0 / 1,000 japa"), TIMEOUT)
    }

    @Test
    fun home_listsSectionsAndOpensGitaWidgetPage() {
        // Expected: back from Japa lands on Home, with a tile per section.
        waitForTag(TestTags.BACK)
        rule.onNodeWithTag(TestTags.BACK).performClick()
        waitForTag(HomeTags.GRID)
        listOf("japa", "sankalpa", "breath", "lotus", "widget", "more").forEach { scrollToTile(it) }

        // Expected: the lotus is drawn, and a breathing session starts and stops.
        openTile("lotus")
        waitForTag(LotusTags.FLOWER)
        rule.onNodeWithContentDescription("Back").performClick()
        waitForTag(HomeTags.GRID)
        openTile("breath")
        waitForTag(BreathTags.START)
        rule.onNodeWithTag(BreathTags.START).performClick()
        waitForText("Breathe out")
        rule.onNodeWithTag(BreathTags.STOP).performClick()
        waitForTag(BreathTags.START)
        rule.onNodeWithContentDescription("Back").performClick()
        waitForTag(HomeTags.GRID)

        // Expected: the Gita widget tile opens its page with a verse preview.
        openTile("widget")
        waitForTag(WidgetTags.PREVIEW)
        waitForText("Bhagavad Gita", substring = true)
        rule.onNodeWithTag(WidgetTags.NEXT).assertIsDisplayed()
        rule.onNodeWithContentDescription("Back").performClick()
        waitForTag(HomeTags.GRID)
    }

    /** Shows a tile; the grid only builds those that fit. */
    private fun scrollToTile(key: String) {
        rule.onNodeWithTag(HomeTags.GRID).performScrollToNode(hasTestTag(HomeTags.TILE_PREFIX + key))
        rule.onNodeWithTag(HomeTags.TILE_PREFIX + key).assertIsDisplayed()
    }

    private fun openTile(key: String) {
        scrollToTile(key)
        rule.onNodeWithTag(HomeTags.TILE_PREFIX + key).performClick()
    }

    private companion object {
        const val TIMEOUT = 10_000L
        const val DEFAULTS_HINT = "Defaults for every count that doesn't set its own."
    }
}
