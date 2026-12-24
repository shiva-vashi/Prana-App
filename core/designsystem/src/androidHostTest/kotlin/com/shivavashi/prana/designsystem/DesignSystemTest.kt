package com.shivavashi.prana.designsystem

import android.view.View
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.designsystem.device.KeepScreenOn
import com.shivavashi.prana.designsystem.generated.resources.Res
import com.shivavashi.prana.designsystem.generated.resources.action_back
import com.shivavashi.prana.designsystem.theme.PranaTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** What features take from the design system: texts, messages, the page and its pieces. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DesignSystemTest {

    @Test
    fun keepScreenOn_lastsUntilTheLastPageThatNeedsItIsGone() = runComposeUiTest {
        var pages by mutableStateOf(setOf("a"))
        lateinit var view: View
        setContent {
            view = LocalView.current
            listOf("a", "b", "off").filter { it in pages }.forEach { key(it) { KeepScreenOn(enabled = it != "off") } }
        }
        fun isOnWith(vararg open: String): Boolean {
            pages = open.toSet()
            waitForIdle()
            return view.keepScreenOn
        }
        assertTrue(isOnWith("a"))
        assertTrue(isOnWith("a", "b"))
        assertTrue(isOnWith("b", "off"))
        assertFalse(isOnWith("off"))
    }

    @Test
    fun formatClock_roundsUpSoZeroIsTheEnd() {
        assertEquals("3:04", formatClock(184.seconds))
        assertEquals("0:01", formatClock(1.milliseconds))
        assertEquals("0:00", formatClock(Duration.ZERO))
    }

    @Test
    fun formatDay_hasNoLeadingZero() = assertDay("3 Nov 2026")

    @Test
    @Config(qualifiers = "hi")
    fun formatDay_inHindi() = assertDay("3 नव॰ 2026")

    @Test
    @Config(qualifiers = "te")
    fun formatDay_inTelugu() = assertDay("3 నవం 2026")

    private fun assertDay(expected: String) = runComposeUiTest {
        var text = ""
        setContent { text = formatDay(LocalDate(2026, 11, 3)) }
        waitForIdle()
        assertEquals(expected, text)
    }

    @Test
    fun formatDays_isSingularOnlyForOne() = assertDays("0 days", "1 day", "1,080 days")

    @Test
    @Config(qualifiers = "hi")
    fun formatDays_inHindi() = assertDays("0 दिन", "1 दिन", "1,080 दिन")

    @Test
    @Config(qualifiers = "te")
    fun formatDays_inTelugu() = assertDays("0 రోజులు", "1 రోజు", "1,080 రోజులు")

    private fun assertDays(vararg expected: String) = runComposeUiTest {
        var texts = emptyList<String>()
        setContent { texts = listOf(0, 1, 1080).map { formatDays(it) } }
        waitForIdle()
        assertEquals(expected.toList(), texts)
    }

    @Test
    fun formatPercent_isRoundedDownButNeverOneTooLow() {
        (0..100).forEach { assertEquals("$it%", formatPercent(it.toLong(), 100)) }
        val texts = listOf(formatPercent(999, 1_000), formatPercent(5, 4), formatPercent(3, 0))
        assertEquals(listOf("99%", "100%", "100%"), texts)
    }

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
    fun statRow_isReadOutAsOne() = runComposeUiTest {
        setContent { PranaTheme { StatRow("Longest streak", "12 days") } }
        onNode(hasText("Longest streak") and hasText("12 days")).assertExists()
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
    fun numberField_reportsWhatIsTypedAndShowsAnErrorOnlyWhenThereIsOne() = runComposeUiTest {
        var text by mutableStateOf("5")
        setContent {
            PranaTheme {
                NumberField(
                    value = text,
                    onValueChange = { text = it },
                    label = "Minutes",
                    modifier = Modifier.testTag("minutes"),
                    error = "Up to 60".takeIf { text == "99" },
                )
            }
        }
        onNodeWithText("Minutes").assertExists()
        onNodeWithText("Up to 60").assertDoesNotExist()

        onNodeWithTag("minutes").performTextReplacement("99")

        assertEquals("99", text)
        onNodeWithText("Up to 60").assertExists()
    }

    @Test
    fun sectionHeader_isAHeadingForScreenReaders() = runComposeUiTest {
        setContent { PranaTheme { SectionHeader("Length") } }
        onNode(hasText("Length") and isHeading()).assertExists()
    }

    @Test
    fun messageEffect_showsEachMessageAndReportsItOnlyWhenItIsGone() = runComposeUiTest {
        val snackbar = SnackbarHostState()
        var message by mutableStateOf<StringResource?>(null)
        var shown = 0
        setContent {
            MessageEffect(message, snackbar) {
                shown++
                message = null
            }
        }
        waitForIdle()
        assertNull(snackbar.currentSnackbarData)

        repeat(2) { earlier ->
            message = Res.string.action_back
            waitForIdle()
            assertEquals("Back", snackbar.currentSnackbarData?.visuals?.message)
            assertEquals(earlier, shown)

            snackbar.currentSnackbarData?.dismiss()
            waitForIdle()
            assertEquals(earlier + 1, shown)
            assertNull(message)
        }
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
