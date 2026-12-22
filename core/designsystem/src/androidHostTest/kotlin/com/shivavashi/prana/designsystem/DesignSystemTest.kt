package com.shivavashi.prana.designsystem

import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.designsystem.theme.PranaTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** What features take from the design system: texts, the page, its back button, the switch row, the dialog. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DesignSystemTest {

    @Test
    fun formatClock_roundsUpSoZeroIsTheEnd() {
        assertEquals("3:04", formatClock(184.seconds))
        assertEquals("0:01", formatClock(1.milliseconds))
        assertEquals("0:00", formatClock(Duration.ZERO))
    }

    @Test
    fun formatDay_hasNoLeadingZero() = assertEquals("3 Nov 2026", formatDay(LocalDate(2026, 11, 3)))

    @Test
    fun formatTime_followsThePhonesClock() = runComposeUiTest {
        val texts = mutableListOf<String>()
        setContent {
            texts.clear()
            texts += formatTime(LocalTime(18, 5), is24Hour = true)
            texts += formatTime(LocalTime(18, 5), is24Hour = false)
            texts += formatTime(LocalTime(0, 0), is24Hour = false)
        }
        waitForIdle()
        assertEquals(listOf("18:05", "6:05 PM", "12:00 AM"), texts)
    }

    @Test
    fun switchRow_reportsTheNewValue() = runComposeUiTest {
        val changes = mutableListOf<Boolean>()
        setContent { PranaTheme { SwitchRow("Haptics", checked = true, tag = "haptics", onChange = changes::add) } }
        onNodeWithText("Haptics").assertExists()

        onNodeWithTag("haptics").assertIsOn().performClick()

        assertEquals(listOf(false), changes)
    }

    @Test
    fun pageScaffold_showsTitleAndContent_andGoesBack() = runComposeUiTest {
        var clicks = 0
        setContent { PranaTheme { PageScaffold(title = "About", onBack = { clicks++ }) { Text("Prana") } } }
        onNodeWithText("About").assertExists()
        onNodeWithText("Prana").assertExists()

        onNodeWithContentDescription("Back").performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun backButton_isNamedAndCallsBack() = runComposeUiTest {
        var clicks = 0
        setContent { PranaTheme { BackButton(onClick = { clicks++ }) } }

        onNodeWithContentDescription("Back").performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun confirmDialog_showsItsTextsAndReportsEachAnswer() = runComposeUiTest {
        val answers = mutableListOf<String>()
        setContent {
            PranaTheme {
                ConfirmDialog(
                    title = "Delete this?",
                    body = "It can't be undone.",
                    confirm = "Delete",
                    confirmTag = "confirm",
                    onConfirm = { answers += "confirm" },
                    onDismiss = { answers += "dismiss" },
                    isDestructive = true,
                )
            }
        }
        onNodeWithText("Delete this?").assertExists()
        onNodeWithText("It can't be undone.").assertExists()

        onNodeWithTag("confirm").performClick()
        onNodeWithText("Cancel").performClick()

        assertEquals(listOf("confirm", "dismiss"), answers)
    }
}
