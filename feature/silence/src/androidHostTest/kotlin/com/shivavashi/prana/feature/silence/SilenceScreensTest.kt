package com.shivavashi.prana.feature.silence

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.domain.usecase.SilenceMetric
import com.shivavashi.prana.domain.usecase.SilenceRange
import com.shivavashi.prana.domain.usecase.silencePoints
import com.shivavashi.prana.domain.usecase.silenceStats
import com.shivavashi.prana.model.SilenceSession
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

private val TODAY = LocalDate(2026, 12, 22)

/** A year of sittings that slowly get calmer, with a gap. */
internal val YEAR_OF_SITTINGS: List<SilenceSession> = (0 until 360).filter { it % 2 == 0 && it !in 100..130 }.map {
    SilenceSession(
        id = it + 1L,
        startedAt = T0,
        day = TODAY.minus(it, DateTimeUnit.DAY),
        plannedSeconds = 600,
        actualSeconds = if (it == 0) 510 else 600,
        thoughts = 2 + it / 20 + it % 5,
        attempts = 1 + it / 40,
        note = if (it == 0) "Quiet morning" else "",
    )
}

internal fun insights(sessions: List<SilenceSession> = YEAR_OF_SITTINGS, range: SilenceRange = SilenceRange.YEAR) =
    SilenceInsightsState(
        range = range,
        points = silencePoints(sessions, SilenceMetric.THOUGHTS, range, TODAY),
        stats = silenceStats(sessions, TODAY),
        sessions = sessions,
        isLoading = false,
    )

internal val ENDED = SilenceSession(1, T0, TODAY, plannedSeconds = 600, actualSeconds = 600)

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class SilenceScreensTest {

    private val sent = mutableListOf<SilenceIntent>()
    private val sentByForm = mutableListOf<SilenceFormIntent>()
    private val sentInsights = mutableListOf<SilenceInsightsIntent>()
    private val opened = mutableListOf<String>()
    private val actions = SilenceActions(
        { opened += "start" },
        { opened += "notifications" },
        { opened += "insights" },
        { opened += "back" },
    )

    private fun ComposeUiTest.show(state: SilenceState, form: SilenceFormState = SilenceFormState()) =
        setContent { PranaTheme { SilenceScreen(state, { sent += it }, actions, form, { sentByForm += it }) } }

    @Test
    fun setup_choosesALengthAndStarts() = runComposeUiTest {
        show(SilenceState(SilenceStatus.SETUP))
        onNodeWithTag(SilenceTags.MINUTES_PREFIX + 20).performClick()
        onNodeWithTag(SilenceTags.START).performClick()
        onNodeWithTag(SilenceTags.INSIGHTS).performClick()
        assertEquals(listOf<SilenceIntent>(SilenceIntent.ChangeMinutes("20")), sent)
        assertEquals(listOf("start", "insights"), opened)
        onNodeWithTag(SilenceTags.EXACT_NOTE).assertDoesNotExist()
        onNodeWithTag(SilenceTags.NOTIFICATIONS_NOTE).assertDoesNotExist()
    }

    @Test
    fun setup_explainsWhatThePhoneDoesNotAllow() = runComposeUiTest {
        var state by mutableStateOf(SilenceState(SilenceStatus.SETUP, isAllowed = false, isExact = false))
        setContent { PranaTheme { SilenceScreen(state, { sent += it }, actions) } }
        onNodeWithText("Open settings").performClick()
        assertEquals(listOf("notifications"), opened)
        state = state.copy(isAllowed = true)
        onNodeWithText("Open settings").performClick()
        assertEquals(listOf<SilenceIntent>(SilenceIntent.OpenExactSettings), sent)
    }

    @Test
    fun setup_refusesAnImpossibleLength() = runComposeUiTest {
        show(SilenceState(SilenceStatus.SETUP, typedMinutes = "500"))
        onNodeWithTag(SilenceTags.START).assertIsNotEnabled()
        onNodeWithText("Enter a number from 0.1 to 180.").assertExists()
    }

    @Test
    fun countdown_endsEarlyAndTheBellCloses() = runComposeUiTest {
        var state by mutableStateOf(SilenceState(SilenceStatus.RUNNING, remaining = 245.seconds))
        setContent { PranaTheme { SilenceScreen(state, { sent += it }, actions) } }
        onNodeWithTag(SilenceTags.TIME_LEFT).assertTextEquals("4:05")
        onNodeWithTag(SilenceTags.END).performClick()
        state = state.copy(status = SilenceStatus.RINGING, remaining = 0.seconds)
        onNodeWithTag(SilenceTags.CLOSE).performClick()
        assertEquals(listOf<SilenceIntent>(SilenceIntent.End, SilenceIntent.End), sent)
    }

    @Test
    fun countdown_countsAThoughtForATapAnywhereElse() = runComposeUiTest {
        val running = SilenceSession(1, T0, TODAY, plannedSeconds = 600)
        var state by mutableStateOf(SilenceState(SilenceStatus.RUNNING, session = running, remaining = 245.seconds))
        setContent { PranaTheme { SilenceScreen(state, { sent += it }, actions) } }
        onNodeWithTag(SilenceTags.TAPS).assertDoesNotExist()
        // On the countdown itself, which lies over the tap area, and in a corner.
        onNodeWithTag(SilenceTags.TIME_LEFT).performTouchInput { click() }
        onNodeWithTag(SilenceTags.TAP_AREA).performTouchInput { click(Offset(5f, 5f)) }
        onNodeWithTag(SilenceTags.END).performTouchInput { click() }
        assertEquals(listOf(SilenceIntent.CountThought, SilenceIntent.CountThought, SilenceIntent.End), sent)
        state = state.copy(session = running.copy(taps = listOf(5, 90)))
        onNodeWithTag(SilenceTags.TAPS).assertTextEquals("Thoughts: 2")
        state = state.copy(status = SilenceStatus.RINGING)
        onNodeWithTag(SilenceTags.TAP_AREA).assertDoesNotExist()
    }

    @Test
    fun form_countsByButtonAndByTyping() = runComposeUiTest {
        var state by mutableStateOf(SilenceFormState(ENDED))
        setContent {
            PranaTheme {
                SilenceScreen(SilenceState(SilenceStatus.FORM), {}, actions, state, {
                    if (it is SilenceFormIntent.Change) state = state.copy(form = it.form) else sentByForm += it
                })
            }
        }
        onNodeWithTag(SilenceTags.THOUGHTS + SilenceTags.LESS).assertIsNotEnabled()
        repeat(3) { onNodeWithTag(SilenceTags.THOUGHTS + SilenceTags.MORE).performClick() }
        onNodeWithTag(SilenceTags.THOUGHTS + SilenceTags.LESS).performClick()
        onNodeWithTag(SilenceTags.ATTEMPTS).performTextReplacement("1a२")
        onNodeWithTag(SilenceTags.NOTE).performTextReplacement("calm")
        onNodeWithTag(SilenceTags.SAVE).performClick()
        assertEquals(SilenceForm("2", "12", "calm"), state.form)
        assertEquals(listOf<SilenceFormIntent>(SilenceFormIntent.Save), sentByForm)
        onNodeWithTag(SilenceTags.ATTEMPTS).performTextReplacement("")
        onNodeWithTag(SilenceTags.SAVE).assertIsNotEnabled()
    }

    @Test
    fun form_showsWhenThoughtsCame() = runComposeUiTest {
        var state by mutableStateOf(SilenceFormState(ENDED.copy(taps = listOf(65, 200))))
        setContent { PranaTheme { SilenceScreen(SilenceState(SilenceStatus.FORM), {}, actions, state) } }
        onNodeWithTag(SilenceTags.BEADS).assertContentDescriptionEquals("Thoughts came at 1:05, 3:20")
        state = state.copy(session = ENDED)
        onNodeWithTag(SilenceTags.BEADS).assertDoesNotExist()
    }

    @Test
    fun form_discardsOnlyAfterConfirming() = runComposeUiTest {
        show(SilenceState(SilenceStatus.FORM), SilenceFormState(ENDED))
        onNodeWithTag(SilenceTags.DISCARD).performClick()
        onNodeWithText("Cancel").performClick()
        assertEquals(emptyList(), sentByForm)
        onNodeWithTag(SilenceTags.DISCARD).performClick()
        onNodeWithTag(SilenceTags.CONFIRM).performClick()
        assertEquals(listOf<SilenceFormIntent>(SilenceFormIntent.Discard), sentByForm)
    }

    @Test
    fun aFailedWrite_isSaid() = runComposeUiTest {
        show(SilenceState(SilenceStatus.SETUP, hasError = true))
        onNodeWithText("That could not be saved. Please try again.").assertExists()
    }

    private fun ComposeUiTest.showInsights(state: SilenceInsightsState) =
        setContent { PranaTheme { SilenceInsightsScreen(state, { sentInsights += it }, {}) } }

    @Test
    fun insights_changeTheGraphAndTellABarsValue() = runComposeUiTest {
        showInsights(insights(range = SilenceRange.MONTH))
        onNodeWithTag(SilenceTags.RANGE_PREFIX + "QUARTER").performClick()
        onNodeWithTag(SilenceTags.METRIC_PREFIX + "MINUTES").performClick()
        assertEquals(
            listOf(
                SilenceInsightsIntent.ChooseRange(SilenceRange.QUARTER),
                SilenceInsightsIntent.ChooseMetric(SilenceMetric.MINUTES),
            ),
            sentInsights,
        )
        // 2 thoughts in 8:30 minutes are 2.4 in ten; yesterday had no sitting.
        onNodeWithTag(SilenceTags.CHART).performTouchInput { click(Offset(right - 2, centerY)) }
        onNodeWithTag(SilenceTags.CHART_VALUE).assertTextEquals("22 Dec 2026: 2.4")
        onNodeWithTag(SilenceTags.CHART).performTouchInput { click(Offset(right - width / 20, centerY)) }
        onNodeWithTag(SilenceTags.CHART_VALUE).assertTextContains("21 Dec 2026: no session")
    }

    // Robolectric never settles a text field in a dialog on the taller screen.
    @Test
    @Config(qualifiers = "w320dp-h470dp")
    fun insights_editAndDeleteAPastSitting() = runComposeUiTest {
        showInsights(insights())
        val row = SilenceTags.ROW_PREFIX + 1
        onNodeWithTag(SilenceTags.INSIGHTS_LIST).performScrollToNode(hasTestTag(row))
        onNodeWithTag(row).performClick()
        onNodeWithTag(SilenceTags.THOUGHTS).performTextReplacement("7")
        onNodeWithTag(SilenceTags.SAVE).performClick()
        onNodeWithTag(row).performClick()
        onNodeWithTag(SilenceTags.DELETE).performClick()
        onNodeWithTag(SilenceTags.CONFIRM).performClick()
        assertEquals(
            listOf(
                SilenceInsightsIntent.Edit(1, SilenceForm("7", "1", "Quiet morning")),
                SilenceInsightsIntent.Delete(1),
            ),
            sentInsights,
        )
    }

    @Test
    fun insights_withoutSittings_saySo() = runComposeUiTest {
        showInsights(insights(emptyList()))
        onNodeWithText("Your insights appear here after your first saved session.").assertExists()
        onNodeWithTag(SilenceTags.CHART).assertDoesNotExist()
    }

    @Test
    fun values_showADecimalOnlyWhenItSaysSomething() =
        assertEquals(listOf("0", "4", "4.3", "1,200"), listOf(0.0, 4.0, 4.26, 1_200.01).map(::formatValue))
}
