package com.shivavashi.prana.designsystem

import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.designsystem.theme.PranaTheme
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/** The shared controls that every feature uses. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ControlsTest {

    @Test
    fun choiceBar_showsTheChosenOneAndReportsAnother() = runComposeUiTest {
        val chosen = mutableListOf<Int>()
        setContent {
            PranaTheme { ChoiceBar(listOf(5, 10), selected = 5, chosen::add, tag = { "m$it" }) { "$it min" } }
        }
        onNodeWithTag("m5").assertIsSelected()

        onNodeWithTag("m10").assertIsNotSelected().performClick()

        assertEquals(listOf(10), chosen)
    }

    @Test
    fun dialog_hasCancelUnlessOtherButtonsAreGiven() = runComposeUiTest {
        val clicks = mutableListOf<String>()
        setContent {
            PranaTheme {
                PranaDialog("Name", { clicks += "cancel" }, DialogAction("Save", "save") { clicks += "save" }) {
                    Text("Body")
                }
            }
        }
        onNodeWithText("Body").assertExists()

        onNodeWithTag("save").assertIsEnabled().performClick()
        onNodeWithText("Cancel").performClick()

        assertEquals(listOf("save", "cancel"), clicks)
    }

    @Test
    fun dialog_withThreeButtonsReportsEach_andADisabledOneNot() = runComposeUiTest {
        val clicks = mutableListOf<String>()
        fun action(name: String, isEnabled: Boolean = true) = DialogAction(name, name, isEnabled) { clicks += name }
        setContent {
            PranaTheme {
                PranaDialog("Delete?", {}, action("keep", false), listOf(action("all"), action("no"))) { Text("Body") }
            }
        }
        onNodeWithTag("keep").assertIsNotEnabled().performClick()
        onNodeWithTag("all").performClick()
        onNodeWithTag("no").performClick()

        assertEquals(listOf("all", "no"), clicks)
        onNodeWithText("Cancel").assertDoesNotExist()
    }

    @Test
    fun rowGroup_leavesOutAMissingRow() = runComposeUiTest {
        setContent { PranaTheme { RowGroup({ Text("One") }, null, { Text("Two") }) } }
        onNodeWithText("One").assertExists()
        onNodeWithText("Two").assertExists()
    }
}
