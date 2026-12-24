package com.shivavashi.prana.feature.lotus

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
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
            "A pond with lotuses in four colours. Flowers in bloom: red 31, yellow 14, blue 1, violet 0. Lamps: 2.",
        )
        onNodeWithText("1,234,567 japa").assertExists()
        onNodeWithText("Next red flower: 89 japa to go").assertExists()
        waitForIdle()
        assertEquals<List<LotusIntent>>(listOf(LotusIntent.Seen(1_234_567)), sent)
    }

    @Test
    fun aColour_isFilteredByItsCardAndBackToAll() = runComposeUiTest {
        showPond(Lotus(LotusGrowth(50), seen = 50))
        val red = onNodeWithContentDescription("Red, flowers in bloom: 0")
        red.performClick()
        red.assertIsSelected()
        onNodeWithText("Red").assertExists()
        onNodeWithText("Next flower: 58 japa to go").assertExists()
        onNodeWithText("1 flower = 108 japa").assertExists()
        onNodeWithText("All flowers").performClick()
        red.assertIsNotSelected()
        onNodeWithText("50 japa").assertExists()
        onNodeWithText("All flowers").assertDoesNotExist()
        red.performClick()
        red.performClick()
        red.assertIsNotSelected()
    }

    @Test
    fun theWordsUnderTheCards_openTheSummary() = runComposeUiTest {
        var opened = 0
        setContent { PondScreen(LotusState(Lotus(LotusGrowth(50), seen = 50)), sent::add, { opened++ }, {}) }
        onNodeWithText("50 japa").performClick()
        onNodeWithTag(LotusTags.section(PondSection.RED)).performClick()
        onNodeWithText("1 flower = 108 japa").performClick()
        assertEquals(2, opened)
    }

    @Test
    fun draggingAround_keepsTheFilter() = runComposeUiTest {
        showPond(Lotus(LotusGrowth(50), seen = 50), open = PondSection.RED)
        onNodeWithTag(LotusTags.POND).performTouchInput { swipe(centerRight, centerLeft) }
        onNodeWithTag(LotusTags.section(PondSection.RED)).assertIsSelected()
    }

    @Test
    fun thePond_isLargerThanTheViewUntilAllOfItIsShown() = runComposeUiTest {
        showPond(Lotus(LotusGrowth(50), seen = 50))
        onNodeWithText("Whole pond").performClick()
        onNodeWithText("Whole pond").assertDoesNotExist()
        onNodeWithTag(LotusTags.POND).performCustomAccessibilityActionWithLabel("Zoom in")
        onNodeWithText("Whole pond").assertExists()
        onNodeWithTag(LotusTags.POND).performCustomAccessibilityActionWithLabel("Zoom out")
        onNodeWithText("Whole pond").assertDoesNotExist()
    }

    @Test
    fun aDoubleTap_zoomsInButASingleOneDoesNot() = runComposeUiTest {
        showPond(Lotus(LotusGrowth(50), seen = 50))
        onNodeWithText("Whole pond").performClick()
        onNodeWithTag(LotusTags.POND).performTouchInput { click() }
        mainClock.advanceTimeBy(1_000)
        onNodeWithText("Whole pond").assertDoesNotExist()
        onNodeWithTag(LotusTags.POND).performTouchInput { doubleClick() }
        mainClock.advanceTimeBy(1_000)
        onNodeWithText("Whole pond").assertExists()
    }

    @Test
    fun aTapInThePond_onlyTouchesTheWater() = runComposeUiTest {
        showPond(Lotus(LotusGrowth(50), seen = 50))
        onNodeWithTag(LotusTags.POND).performTouchInput { click(percentOffset(0.7f, 0.7f)) }
        onNodeWithText("Violet").assertDoesNotExist()
        onNodeWithText("All flowers").assertDoesNotExist()
    }

    @Test
    fun aSectionPickedInTheSummary_isShownFirst() = runComposeUiTest {
        showPond(Lotus(LotusGrowth(50), seen = 50), open = PondSection.BLUE)
        onNodeWithText("1 flower = 1,080,000 japa").assertExists()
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
    fun summary_showsFlowersAndHowFarTheNextOneIs() = runComposeUiTest {
        var opened: PondSection? = null
        showSummary(Lotus(LotusGrowth(1_234_567, diyas = 2))) { opened = it }
        listOf("0 in bloom (0", "1 in bloom (1,080,000", "14 in bloom (151,200", "31 in bloom (3,348")
            .forEach { onNodeWithText("$it japa)", useUnmergedTree = true).assertExists() }
        listOf("106,765,433", "925,433", "7,433", "89")
            .forEach { onNodeWithText("Next flower: $it japa to go", useUnmergedTree = true).assertExists() }
        listOf("108,000,000", "1,080,000", "10,800", "108")
            .forEach { onNodeWithText("1 flower = $it japa", useUnmergedTree = true).assertExists() }
        listOf("Red", "Yellow", "Blue", "Violet")
            .forEach { onNodeWithText(it, useUnmergedTree = true).assertExists() }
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
        field.performTextReplacement("10,८00")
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
