package com.shivavashi.prana.feature.counter

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.feature.counter.Fixtures.gayatri
import com.shivavashi.prana.feature.counter.Fixtures.navaratri
import com.shivavashi.prana.feature.counter.Fixtures.navaratriGroup
import com.shivavashi.prana.feature.counter.Fixtures.started
import com.shivavashi.prana.feature.counter.common.GlobalSettingsDialog
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.common.UiError
import com.shivavashi.prana.feature.counter.detail.CountGroupsIntent
import com.shivavashi.prana.feature.counter.detail.CounterDialog
import com.shivavashi.prana.feature.counter.detail.CounterIntent
import com.shivavashi.prana.feature.counter.detail.CounterScreen
import com.shivavashi.prana.feature.counter.detail.CounterState
import com.shivavashi.prana.model.CountSettings
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.CounterViewMode
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.model.MAX_GROUP_TARGET
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

/** The counter page's dialogs, buttons and messages. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class CounterDialogsTest {

    private val intents = mutableListOf<CounterIntent>()

    /** What both of the page's ViewModels get, in this order. */
    private val sent = mutableListOf<Any>()
    private val quiet = CounterSettings(sound = false, haptics = false)

    private fun state(dialog: CounterDialog? = null, view: CounterViewMode = CounterViewMode.BIG_PLUS) = CounterState(
        count = gayatri.copy(view = view),
        settings = quiet,
        isLoading = false,
        groups = listOf(navaratri),
        dialog = dialog,
    )

    private fun ComposeUiTest.show(state: CounterState) = setContent {
        PranaTheme {
            CounterScreen(
                state,
                {
                    intents += it
                    sent += it
                },
                onBack = {},
                onGroupsIntent = { sent += it },
            )
        }
    }

    @Test
    fun editCount_setsTheTypedTotal() = runComposeUiTest {
        show(state(CounterDialog.EditCount))
        onNodeWithTag(TestTags.DONE_FIELD).performTextReplacement("")
        onNodeWithTag(TestTags.CONFIRM).assertIsNotEnabled()
        onNodeWithTag(TestTags.DONE_FIELD).performTextReplacement("१००8")
        onNodeWithTag(TestTags.DONE_FIELD).assertTextContains("1008")
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(CounterIntent.SaveDone(1008), intents.last())
    }

    @Test
    fun editCount_takesAsManyDigitsAsAGroupsTarget() = runComposeUiTest {
        show(state(CounterDialog.EditCount))
        onNodeWithTag(TestTags.DONE_FIELD).performTextReplacement("$MAX_GROUP_TARGET")
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(CounterIntent.SaveDone(MAX_GROUP_TARGET), intents.last())
    }

    @Test
    fun settings_savesPerCountOverrides() = runComposeUiTest {
        show(state(CounterDialog.Settings))
        onNode(hasText("Classic") and hasAnyAncestor(isDialog())).performScrollTo().performClick()
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(
            CounterIntent.SaveSettings(CountSettings(null, CounterViewMode.CLASSIC, null, null)),
            intents.last(),
        )
    }

    @Test
    fun confirmReset_resetsTheCount() = runComposeUiTest {
        show(state(CounterDialog.ConfirmReset))
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(CounterIntent.ConfirmReset, intents.last())
    }

    @Test
    fun groups_savesMembershipOrStartsANewGroup() = runComposeUiTest {
        show(state(CounterDialog.Groups))
        onNode(hasText("Navaratri Sadhana") and hasAnyAncestor(isDialog())).performScrollTo().performClick()
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(
            listOf(CounterIntent.DismissDialog, CountGroupsIntent.SaveGroups(setOf(navaratriGroup.id))),
            sent,
        )
        onNode(hasText("+ New group…")).performScrollTo().performClick()
        assertEquals(CounterIntent.OpenDialog(CounterDialog.NewGroup), intents.last())
    }

    @Test
    fun newGroup_includesThisCount() = runComposeUiTest {
        show(state(CounterDialog.NewGroup))
        onNodeWithTag(TestTags.GROUP_NAME).performTextReplacement("Shravan")
        onNodeWithTag(TestTags.GROUP_TARGET).performTextReplacement("५०००")
        onNodeWithTag(TestTags.GROUP_TARGET).assertTextContains("5000")
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(
            listOf(
                CounterIntent.DismissDialog,
                CountGroupsIntent.CreateGroup(GroupInput("Shravan", "", 5000, null, setOf(gayatri.id))),
            ),
            sent,
        )
    }

    @Test
    fun newGroup_cannotTakeTheNameOfAnotherGroup() = runComposeUiTest {
        show(state(CounterDialog.NewGroup))
        onNodeWithTag(TestTags.GROUP_TARGET).performTextReplacement("5000")
        onNodeWithTag(TestTags.GROUP_NAME).performTextReplacement(" navaratri sadhana ")
        onNodeWithTag(TestTags.CONFIRM).assertIsNotEnabled()
        onNodeWithTag(TestTags.GROUP_NAME).performTextReplacement("Navaratri Sadhana 2")
        onNodeWithTag(TestTags.CONFIRM).assertIsEnabled()
    }

    @Test
    fun bigPlus_undoOneDecrements() = runComposeUiTest {
        show(state())
        onNodeWithContentDescription("Undo one").performClick()
        assertEquals(CounterIntent.Decrement, intents.last())
    }

    @Test
    fun classic_plusAndMinusAdjust() = runComposeUiTest {
        show(state(view = CounterViewMode.CLASSIC))
        onNodeWithContentDescription("Add one").performClick()
        assertEquals(CounterIntent.Increment, intents.last())
        onNodeWithContentDescription("Remove one").performClick()
        assertEquals(CounterIntent.Decrement, intents.last())
    }

    @Test
    fun completedCount_showsLockedBanner() = runComposeUiTest {
        val locked = state().copy(count = gayatri.copy(goal = 324, completedAt = started))
        show(locked)
        onNodeWithTag(TestTags.LOCKED).assertExists()
    }

    @Test
    fun error_isShownThenCleared() = runComposeUiTest {
        show(state().copy(error = UiError.Storage))
        waitUntil(timeoutMillis = 10_000) { CounterIntent.DismissError in intents }
    }

    /** Compose resources don't unescape \' like Android's aapt does, so apostrophes must be plain in strings.xml. */
    @Test
    fun resourceText_showsApostrophesWithoutBackslashes() = runComposeUiTest {
        setContent { PranaTheme { GlobalSettingsDialog(settings = quiet, onSave = {}, onDismiss = {}) } }
        onNode(hasText("Defaults for every count that doesn't set its own.")).assertExists()
    }
}
