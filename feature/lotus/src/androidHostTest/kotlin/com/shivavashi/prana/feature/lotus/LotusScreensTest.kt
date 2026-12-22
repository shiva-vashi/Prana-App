package com.shivavashi.prana.feature.lotus

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.domain.usecase.Lotus
import com.shivavashi.prana.model.LotusGrowth
import com.shivavashi.prana.model.PondSection
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The pond and its summary say in words what is drawn. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class LotusScreensTest {

    private val sent = mutableListOf<LotusIntent>()

    private fun ComposeUiTest.showPond(lotus: Lotus?, open: PondSection? = null) =
        setContent { PondScreen(LotusState(lotus), sent::add, {}, {}, open) }

    private fun ComposeUiTest.showSummary(lotus: Lotus, onOpen: (PondSection) -> Unit = {}) =
        setContent { SummaryScreen(LotusState(lotus), sent::add, onOpen) {} }

    @Test
    fun pond_isDescribedAndRemembersWhatItShowed() = runComposeUiTest {
        showPond(Lotus(LotusGrowth(1_234_567, diyas = 2)))
        onNodeWithTag(LotusTags.POND).assertContentDescriptionEquals(
            "A pond with four sections. Flowers in bloom: red 31, yellow 14, blue 1, violet 0. Lamps: 2.",
        )
        onNodeWithText("1,234,567 japa").assertExists()
        onNodeWithText("Next flower: 89 japa to go").assertExists()
        waitForIdle()
        assertEquals<List<LotusIntent>>(listOf(LotusIntent.Seen(1_234_567)), sent)
    }

    @Test
    fun aSection_opensByItsButtonAndClosesWithTheWholePond() = runComposeUiTest {
        showPond(Lotus(LotusGrowth(50), seen = 50))
        onNodeWithContentDescription("Red section, flowers in bloom: 0").performClick()
        onNodeWithTag(LotusTags.section(PondSection.RED)).assertIsSelected()
        onNodeWithText("Red · Muladhara (root)").assertExists()
        onNodeWithText("Growing: 50 of 108 japa").assertExists()
        onNodeWithContentDescription("Whole pond").performClick()
        onNodeWithText("50 japa").assertExists()
    }

    @Test
    fun aSection_opensWithATapInThePond() = runComposeUiTest {
        showPond(Lotus(LotusGrowth(50), seen = 50))
        onNodeWithTag(LotusTags.POND).performTouchInput { click(percentOffset(0.7f, 0.7f)) }
        onNodeWithText("Violet · Sahasrara (crown)").assertExists()
    }

    @Test
    fun aSectionPickedInTheSummary_isShownFirst() = runComposeUiTest {
        showPond(Lotus(LotusGrowth(50), seen = 50), open = PondSection.BLUE)
        onNodeWithText("Expression and truth").assertExists()
    }

    @Test
    fun aClearing_isToldAndSeenOnlyWhenItIsOver() = runComposeUiTest {
        mainClock.autoAdvance = false
        showPond(Lotus(LotusGrowth(10_800), seen = 10_692))
        mainClock.advanceTimeBy(1_000)
        onNodeWithText("Red cleared: its 100 flowers became a new one in Yellow.").assertExists()
        assertTrue(sent.isEmpty())
        mainClock.advanceTimeBy(5_000)
        assertEquals<List<LotusIntent>>(listOf(LotusIntent.Seen(10_800)), sent)
        mainClock.advanceTimeBy(6_000)
        onNodeWithText("Red cleared", substring = true).assertDoesNotExist()
    }

    @Test
    fun aTap_skipsTheAnimation() = runComposeUiTest {
        mainClock.autoAdvance = false
        showPond(Lotus(LotusGrowth(10_800), seen = 10_692))
        mainClock.advanceTimeBy(500)
        onNodeWithTag(LotusTags.POND).performTouchInput { click(center) }
        mainClock.advanceTimeBy(700)
        assertEquals<List<LotusIntent>>(listOf(LotusIntent.Seen(10_800)), sent)
    }

    @Test
    fun lessJapa_isShownWithoutAnimation() = runComposeUiTest {
        mainClock.autoAdvance = false
        showPond(Lotus(LotusGrowth(10_799), seen = 10_800))
        mainClock.advanceTimeBy(100)
        assertEquals<List<LotusIntent>>(listOf(LotusIntent.Seen(10_799)), sent)
    }

    @Test
    fun loading_showsOnlyTheBar() = runComposeUiTest {
        showPond(null)
        onNodeWithTag(LotusTags.POND).assertDoesNotExist()
        onNodeWithContentDescription("Back").assertExists()
    }

    @Test
    fun summary_countsEveryJapaOnce() = runComposeUiTest {
        var opened: PondSection? = null
        showSummary(Lotus(LotusGrowth(1_234_567, diyas = 2))) { opened = it }
        listOf("0 · 0", "1 · 1,080,000", "14 · 151,200", "31 · 3,348")
            .forEach { onNodeWithText("In bloom: $it japa", useUnmergedTree = true).assertExists() }
        // Only red shows the flower that is growing.
        onNodeWithText("Growing: ", substring = true, useUnmergedTree = true).assertExists()
        onNodeWithText("Growing: 19 of 108 japa", useUnmergedTree = true).assertExists()
        onNodeWithText("Completed sankalpas: 2").assertExists()
        onNodeWithText("by you", substring = true).assertDoesNotExist()
        onNodeWithTag(LotusTags.section(PondSection.YELLOW)).performScrollTo().performClick()
        assertEquals(PondSection.YELLOW, opened)
    }

    @Test
    fun editing_acceptsOnlyAPossibleTotal() = runComposeUiTest {
        showSummary(Lotus(LotusGrowth(50)))
        onNodeWithText("Edit total").performClick()
        onNodeWithText("Use my recorded japa").assertDoesNotExist()
        val field = onNodeWithTag(LotusTags.EDIT_FIELD)
        listOf("", "1000000000001").forEach {
            field.performTextReplacement(it)
            onNodeWithText("Save").assertIsNotEnabled()
        }
        field.performTextReplacement("10,800")
        onNodeWithText("Save").performClick()
        assertEquals<List<LotusIntent>>(listOf(LotusIntent.SetTotal(10_800)), sent)
        onNodeWithTag(LotusTags.EDIT_FIELD).assertDoesNotExist()
    }

    @Test
    fun anEditedTotal_saysSoAndCanBeTakenBack() = runComposeUiTest {
        var lotus by mutableStateOf(Lotus(LotusGrowth(10_800), added = 10_750))
        setContent { SummaryScreen(LotusState(lotus), sent::add, {}) {} }
        onNodeWithText("Includes 10,750 added by you").assertExists()
        onNodeWithText("Edit total").performClick()
        onNodeWithText("Use my recorded japa").performClick()
        assertEquals<List<LotusIntent>>(listOf(LotusIntent.SetTotal(null)), sent)
        lotus = Lotus(LotusGrowth(0), added = -50)
        onNodeWithText("Without 50 taken off by you").assertExists()
    }

    @Test
    fun aFailedEdit_showsAMessage() = runComposeUiTest {
        setContent { SummaryScreen(LotusState(hasError = true), {}, {}) {} }
        onNodeWithText("Couldn't save — please try again.").assertExists()
    }
}
