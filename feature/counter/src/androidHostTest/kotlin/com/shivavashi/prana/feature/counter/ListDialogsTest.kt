package com.shivavashi.prana.feature.counter

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.feature.counter.Fixtures.gayatri
import com.shivavashi.prana.feature.counter.Fixtures.listState
import com.shivavashi.prana.feature.counter.Fixtures.navaratri
import com.shivavashi.prana.feature.counter.Fixtures.navaratriGroup
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.common.UiError
import com.shivavashi.prana.feature.counter.common.Undoable
import com.shivavashi.prana.feature.counter.list.CountListIntent
import com.shivavashi.prana.feature.counter.list.CountListScreen
import com.shivavashi.prana.feature.counter.list.CountListState
import com.shivavashi.prana.feature.counter.list.GroupIntent
import com.shivavashi.prana.feature.counter.list.GroupScreen
import com.shivavashi.prana.feature.counter.list.GroupState
import com.shivavashi.prana.feature.counter.list.ListDialog
import com.shivavashi.prana.feature.counter.list.ListNotice
import com.shivavashi.prana.feature.counter.list.OpenInsights
import com.shivavashi.prana.feature.counter.list.shareMessage
import com.shivavashi.prana.model.CountSettings
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.model.SortField
import com.shivavashi.prana.model.SortOption
import com.shivavashi.prana.model.ThemeMode
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Every list-page dialog and menu sends the intent its button promises. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class ListDialogsTest {

    private val intents = mutableListOf<CountListIntent>()
    private val groupIntents = mutableListOf<GroupIntent>()
    private val groupState = GroupState(
        progress = navaratri,
        counts = listState.counts,
        groups = listState.allGroups,
        isLoading = false,
    )
    private val inDialog: SemanticsMatcher = hasAnyAncestor(isDialog())

    private fun ComposeUiTest.showList(
        state: CountListState,
        onOpenCount: (Long) -> Unit = {
        },
        onInsights: (Long) -> Unit = {},
    ) = setContent {
        PranaTheme {
            CountListScreen(
                state,
                { intents += it },
                onOpenCount = onOpenCount,
                onOpenInsights = OpenInsights(group = onInsights),
            )
        }
    }

    private fun ComposeUiTest.clickInDialog(text: String) = onNode(
        hasText(text) and inDialog,
    ).performScrollTo().performClick()

    // Tall enough to show the whole dialog: performScrollTo only scrolls the chip row itself.
    @Test
    @Config(qualifiers = "h900dp")
    fun globalSettings_savesChangedChoices() = runComposeUiTest {
        showList(listState.copy(dialog = ListDialog.GlobalSettings))
        clickInDialog("Classic")
        onNodeWithTag(TestTags.SOUND_SWITCH).performClick()
        onNodeWithTag(TestTags.KEEP_SCREEN_ON_SWITCH).performScrollTo().performClick()
        onNodeWithTag(TestTags.EYES_CLOSED_SWITCH).performScrollTo().performClick()
        clickInDialog("Night")
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(
            CountListIntent.SaveGlobalSettings(
                CounterSettings(
                    defaultView = CounterViewMode.CLASSIC,
                    sound = false,
                    theme = ThemeMode.DARK,
                    keepScreenOn = false,
                    showEyesClosed = false,
                ),
            ),
            intents.last(),
        )
    }

    // One node with the label and the state, so TalkBack doesn't read a switch without a name.
    @Test
    @Config(qualifiers = "h900dp")
    fun globalSettings_switchHasItsLabelAndTurnsOffFromIt() = runComposeUiTest {
        showList(listState.copy(dialog = ListDialog.GlobalSettings))
        val sound = onNode(hasTestTag(TestTags.SOUND_SWITCH) and hasText("Click sound"))
        sound.assertIsOn()
        clickInDialog("Click sound")
        sound.assertIsOff()
    }

    @Test
    fun rename_savesTrimmedTitleAndBlocksBlank() = runComposeUiTest {
        showList(listState.copy(dialog = ListDialog.Rename(gayatri)))
        onNodeWithTag(TestTags.TITLE_FIELD).performTextReplacement("   ")
        onNodeWithTag(TestTags.CONFIRM).assertIsNotEnabled()
        onNodeWithTag(TestTags.TITLE_FIELD).performTextReplacement("  Gayatri 108 ")
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(CountListIntent.Rename(gayatri.id, "Gayatri 108"), intents.last())
    }

    @Test
    fun confirmDelete_deletesTheCount() = runComposeUiTest {
        showList(listState.copy(dialog = ListDialog.ConfirmDelete(gayatri)))
        onNodeWithText("Delete “Gayatri”?").assertExists()
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(CountListIntent.Delete(gayatri), intents.last())
    }

    @Test
    fun confirmReset_resetsTheCount() = runComposeUiTest {
        showList(listState.copy(dialog = ListDialog.ConfirmReset(gayatri)))
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(CountListIntent.ConfirmReset(gayatri), intents.last())
    }

    @Test
    fun cancel_dismissesTheDialog() = runComposeUiTest {
        showList(listState.copy(dialog = ListDialog.ConfirmReset(gayatri)))
        onNode(hasText("Cancel") and inDialog).performClick()
        assertEquals(CountListIntent.DismissDialog, intents.last())
    }

    @Test
    fun countSettings_bigMinusNeedsGoalThenSaves() = runComposeUiTest {
        showList(listState.copy(dialog = ListDialog.CountSettings(gayatri)))
        clickInDialog("Big Minus")
        onNodeWithTag(TestTags.GOAL_REQUIRED).assertExists()
        onNodeWithTag(TestTags.CONFIRM).assertIsNotEnabled()
        onNodeWithTag(TestTags.GOAL_FIELD).performTextReplacement("1o8")
        onNodeWithTag(TestTags.CONFIRM).assertIsEnabled().performClick()
        assertEquals(
            CountListIntent.SaveCountSettings(gayatri.id, CountSettings(18, CounterViewMode.BIG_MINUS, null, null)),
            intents.last(),
        )
    }

    @Test
    fun countSettings_opensGroups() = runComposeUiTest {
        showList(listState.copy(dialog = ListDialog.CountSettings(gayatri)))
        onNodeWithTag(TestTags.OPEN_GROUPS).performClick()
        assertEquals(CountListIntent.OpenDialog(ListDialog.CountGroups(gayatri)), intents.last())
    }

    @Test
    fun countGroups_addsTheCountToAnActiveGroup() = runComposeUiTest {
        showList(listState.copy(dialog = ListDialog.CountGroups(gayatri)))
        onNodeWithText("Groups for “Gayatri”").assertExists()
        clickInDialog("Navaratri Sadhana")
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(CountListIntent.SaveCountGroups(gayatri.id, setOf(navaratriGroup.id)), intents.last())
    }

    @Test
    fun countGroups_startsANewGroupWithTheCount() = runComposeUiTest {
        showList(listState.copy(dialog = ListDialog.CountGroups(gayatri)))
        clickInDialog("+ New group…")
        assertEquals(CountListIntent.OpenDialog(ListDialog.NewGroup(setOf(gayatri.id))), intents.last())
    }

    @Test
    fun countGroups_saysWhenThereAreNoActiveGroups() = runComposeUiTest {
        val noGroups = listState.copy(
            overview = listState.overview.copy(groups = emptyList(), completed = emptyList()),
            dialog = ListDialog.CountGroups(gayatri),
        )
        showList(noGroups)
        onNodeWithText("No active groups yet.").assertExists()
    }

    @Test
    fun newGroup_savesNameTargetAndChosenCounts() = runComposeUiTest {
        showList(listState.copy(dialog = ListDialog.NewGroup(setOf(gayatri.id))))
        onNodeWithTag(TestTags.GROUP_NAME).performTextReplacement("Ekadashi")
        onNodeWithTag(TestTags.GROUP_TARGET).performTextReplacement("1008")
        clickInDialog("Gayatri")
        clickInDialog("Om Namah Shivaya")
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(CountListIntent.SaveGroup(null, GroupInput("Ekadashi", "", 1008, null, setOf(1L))), intents.last())
    }

    @Test
    fun newGroup_rejectsAnExistingName() = runComposeUiTest {
        showList(listState.copy(dialog = ListDialog.NewGroup()))
        onNodeWithTag(TestTags.GROUP_NAME).performTextReplacement("Navaratri Sadhana")
        onNodeWithTag(TestTags.GROUP_TARGET).performTextReplacement("500")
        onNodeWithTag(TestTags.CONFIRM).assertIsNotEnabled()
    }

    @Test
    fun editGroup_keepsPickedDateAndCanClearIt() = runComposeUiTest {
        showList(listState.copy(dialog = ListDialog.EditGroup(navaratriGroup.id)))
        clickInDialog(
            "Target date: 20 Dec 2026",
        )
        onNode(hasText("OK")).performClick()
        clickInDialog("Clear")
        onNodeWithTag(TestTags.GROUP_TARGET).performTextReplacement("12000")
        onNodeWithTag(TestTags.CONFIRM).performClick()
        val expected = GroupInput("Navaratri Sadhana", "For family well-being", 12_000, null, setOf(1L, 3L))
        assertEquals(CountListIntent.SaveGroup(navaratriGroup.id, expected), intents.last())
    }

    @Test
    fun datePicker_cancelLeavesTheDateUnset() = runComposeUiTest {
        showList(listState.copy(dialog = ListDialog.NewGroup()))
        clickInDialog("Target date (optional)")
        onNode(hasText("OK")).assertExists()
        onAllNodes(hasText("Cancel")).onLast().performClick()
        onNode(hasText("OK")).assertDoesNotExist()
        onNode(hasText("Target date (optional)") and inDialog).assertExists()
    }

    @Test
    fun resetGroup_resetsEveryCount() = runComposeUiTest {
        showList(listState.copy(dialog = ListDialog.ResetGroup(navaratriGroup)))
        onNodeWithText("Reset all in “Navaratri Sadhana”?").assertExists()
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(CountListIntent.ConfirmResetGroup(navaratriGroup.id), intents.last())
    }

    @Test
    fun deleteGroup_keepsOrDeletesItsCounts() = runComposeUiTest {
        showList(listState.copy(dialog = ListDialog.DeleteGroup(navaratriGroup)))
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(CountListIntent.DeleteGroup(navaratriGroup.id, false), intents.last())
        onNodeWithTag(TestTags.DELETE_WITH_COUNTS).performClick()
        assertEquals(CountListIntent.DeleteGroup(navaratriGroup.id, true), intents.last())
    }

    @Test
    fun rowMenu_opensEachCountDialog() = runComposeUiTest {
        showList(listState)
        val expected = listOf(
            "Rename" to ListDialog.Rename(gayatri),
            "Groups…" to ListDialog.CountGroups(gayatri),
            "Settings" to ListDialog.CountSettings(gayatri),
            "Reset to 0" to ListDialog.ConfirmReset(gayatri),
            "Delete" to ListDialog.ConfirmDelete(gayatri),
        )
        expected.forEach { (label, dialog) ->
            onAllNodesWithTag(TestTags.ROW_MENU).onFirst().performClick()
            onNode(hasText(label) and hasAnyAncestor(isPopup())).performClick()
            assertEquals(CountListIntent.OpenDialog(dialog), intents.last(), label)
        }
    }

    @Test
    fun groupMenu_sendsEachGroupAction() = runComposeUiTest {
        var insightsFor: Long? = null
        showList(listState, onInsights = { insightsFor = it })
        fun pick(label: String) {
            onAllNodesWithTag(TestTags.GROUP_MENU).onFirst().performClick()
            onNode(hasText(label) and hasAnyAncestor(isPopup())).performClick()
        }
        pick("New count")
        assertEquals(CountListIntent.NewCount(navaratriGroup.id), intents.last())
        pick("Edit")
        assertEquals(CountListIntent.OpenDialog(ListDialog.EditGroup(navaratriGroup.id)), intents.last())
        pick("Reset all to 0")
        assertEquals(CountListIntent.OpenDialog(ListDialog.ResetGroup(navaratriGroup)), intents.last())
        pick("Delete")
        assertEquals(CountListIntent.OpenDialog(ListDialog.DeleteGroup(navaratriGroup)), intents.last())
        pick("Insights")
        assertEquals(navaratriGroup.id, insightsFor)
        pick("Export")
        val shared = org.robolectric.Shadows.shadowOf(org.robolectric.RuntimeEnvironment.getApplication())
            .nextStartedActivity.getParcelableExtra(
                android.content.Intent.EXTRA_INTENT,
                android.content.Intent::class.java,
            )!!
            .getStringExtra(android.content.Intent.EXTRA_TEXT)!!
        assertTrue("https://shiva-vashi.github.io/Prana-App/g.html?n=Navaratri%20Sadhana&t=10000" in shared, shared)
    }

    @Test
    fun shareMessage_leavesTheNameAsItIs() {
        val name = "100%2\$s %1\$s"
        val link = "https://shiva-vashi.github.io/Prana-App/g.html?n=100%252%24s%20%251%24s&t=10000"
        val group = navaratriGroup.copy(name = name, description = null, targetDate = null)
        assertEquals("Join $name: $link", shareMessage(group, "Join %1\$s: %2\$s"))
    }

    @Test
    fun sortMenu_switchesFieldOrFlipsDirection() = runComposeUiTest {
        showList(listState)
        onNodeWithTag(TestTags.SORT).performClick()
        onNodeWithText("Japa count").performClick()
        assertEquals(CountListIntent.SetSort(SortOption(SortField.COUNT, true)), intents.last())
        onNodeWithTag(TestTags.SORT).performClick()
        onNodeWithText("Title").performClick()
        assertEquals(CountListIntent.SetSort(SortOption(SortField.TITLE, false)), intents.last())
        onNodeWithTag(TestTags.SORT).performClick()
        onNodeWithText("Started date").assertContentDescriptionEquals("Descending").performClick()
        assertEquals(CountListIntent.SetSort(SortOption(SortField.STARTED, false)), intents.last())
    }

    @Test
    fun completedSection_showsFinishedGroupsAndCounts() = runComposeUiTest {
        showList(listState)
        onNodeWithTag(TestTags.LIST).performScrollToNode(hasTestTag(TestTags.COMPLETED))
        val heading = onNodeWithText("Completed (2)")
        heading.assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand)).performClick()
        heading.assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse))
        onNodeWithTag(TestTags.LIST).performScrollToNode(hasText("Kartik Deepam"))
        onNodeWithTag(TestTags.LIST).performScrollToNode(hasText("Vishnu Sahasranama"))
    }

    @Test
    fun emptyList_explainsHowToStart() = runComposeUiTest {
        showList(CountListState(isLoading = false))
        onNodeWithText("No counts yet.\nTap + to start one.").assertExists()
    }

    @Test
    fun deletedCount_undoRestoresIt() = runComposeUiTest {
        showList(listState.copy(undoable = Undoable.Deleted(gayatri)))
        onNodeWithText("Deleted “Gayatri”").assertExists()
        onNodeWithText("Undo").performClick()
        waitUntil(timeoutMillis = 10_000) { CountListIntent.Undo in intents }
    }

    @Test
    fun resetCount_offersUndo() = runComposeUiTest {
        showList(listState.copy(undoable = Undoable.Reset(gayatri)))
        onNodeWithText("Reset “Gayatri” to 0").assertExists()
        onNodeWithText("Undo").performClick()
        waitUntil(timeoutMillis = 10_000) { CountListIntent.Undo in intents }
    }

    @Test
    fun undo_goesAwayByItself_soThatAnErrorIsSeen() = runComposeUiTest {
        showList(listState.copy(undoable = Undoable.Deleted(gayatri), error = UiError.Storage))
        onNodeWithText("Undo").assertExists()
        waitUntil(timeoutMillis = 30_000) { CountListIntent.DismissError in intents }
        assertTrue(CountListIntent.ClearUndo in intents)
    }

    @Test
    fun error_isShownThenCleared() = runComposeUiTest {
        showList(listState.copy(error = UiError.Storage))
        waitUntil(timeoutMillis = 10_000) { CountListIntent.DismissError in intents }
    }

    @Test
    fun notice_isClearedAfterShowing() = runComposeUiTest {
        showList(listState.copy(notice = ListNotice.GroupAdded("Ekadashi")))
        waitUntil(timeoutMillis = 10_000) { CountListIntent.NoticeShown in intents }
    }

    @Test
    fun newlyCreatedCount_opensOnce() = runComposeUiTest {
        var opened: Long? = null
        showList(listState.copy(openCountId = 7), onOpenCount = { opened = it })
        waitForIdle()
        assertEquals(7L, opened)
        assertTrue(CountListIntent.CountOpened in intents)
    }

    @Test
    fun groupScreen_deletedCount_undoRestoresIt() = runComposeUiTest {
        showGroup(groupState.copy(undoable = Undoable.Deleted(gayatri)))
        onNodeWithText("Deleted “Gayatri”").assertExists()
        onNodeWithText("Undo").performClick()
        waitUntil(timeoutMillis = 10_000) { CountListIntent.Undo in groupIntents }
    }

    @Test
    fun groupScreen_showsErrorThenClearsIt() = runComposeUiTest {
        showGroup(groupState.copy(error = UiError.Storage))
        waitUntil(timeoutMillis = 10_000) { CountListIntent.DismissError in groupIntents }
    }

    @Test
    fun groupScreen_opensAndAnswersItsDialogs() = runComposeUiTest {
        showGroup(groupState.copy(dialog = ListDialog.EditGroup(navaratriGroup.id)))
        clickInDialog("Gayatri")
        onNodeWithTag(TestTags.CONFIRM).performClick()
        val expected = with(navaratriGroup) { GroupInput(name, description, target, targetDate, setOf(1L, 2L, 3L)) }
        assertEquals(CountListIntent.SaveGroup(navaratriGroup.id, expected), groupIntents.last())
    }

    @Test
    fun groupScreen_leavesOnceTheGroupIsGoneButNotWhileItLoads() = runComposeUiTest {
        var state by mutableStateOf(GroupState())
        var backs = 0
        setContent { PranaTheme { GroupScreen(state, {}, {}, OpenInsights(), { backs++ }) } }
        waitForIdle()
        assertEquals(0, backs)
        state = groupState
        waitForIdle()
        assertEquals(0, backs)
        state = groupState.copy(progress = null)
        waitForIdle()
        assertEquals(1, backs)
    }

    private fun ComposeUiTest.showGroup(state: GroupState) {
        setContent {
            PranaTheme {
                GroupScreen(
                    state = state,
                    onIntent = { groupIntents += it },
                    onOpenCount = {},
                    onOpenInsights = OpenInsights(),
                    onBack = {},
                )
            }
        }
    }
}
