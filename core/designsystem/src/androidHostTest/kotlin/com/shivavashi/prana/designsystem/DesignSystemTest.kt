package com.shivavashi.prana.designsystem

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.designsystem.theme.PranaTheme
import kotlinx.datetime.LocalDate
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** What every feature takes from the design system: texts, the back button and the confirm dialog. */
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
