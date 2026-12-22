package com.shivavashi.prana.feature.lotus

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.domain.usecase.Lotus
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.JapaSource
import com.shivavashi.prana.model.LotusGrowth
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/** The lotus page says in words what it draws. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class LotusScreenTest {

    private fun ComposeUiTest.show(growth: LotusGrowth) = setContent { LotusScreen(LotusState(Lotus(growth)), {}, {}) }

    @Test
    fun newUser_seesAClosedFlowerAndAnEmptyPond() = runComposeUiTest {
        show(LotusGrowth(0, 0))
        onNodeWithText("Petals: 0 of 108").assertExists()
        onNodeWithText("Finished flowers will float here", substring = true).assertExists()
        onNodeWithTag(LotusTags.POND).assertDoesNotExist()
    }

    @Test
    fun growth_isDescribed() = runComposeUiTest {
        // One flower, 12 petals and 42 beads.
        show(LotusGrowth(108L * 108 + 12 * 108 + 42, goldenFlowers = 2))
        onNodeWithTag(LotusTags.FLOWER)
            .assertContentDescriptionEquals("A lotus flower with 12 of its 108 petals open")
        onNodeWithText("Next petal: 42 / 108 japa").assertExists()
        onNodeWithTag(LotusTags.POND)
            .assertContentDescriptionEquals("A pond. Finished flowers: 1. Golden flowers: 2.")
        onNodeWithText("Flowers: 1 · Golden: 2").assertExists()
        onNodeWithText("more", substring = true).assertDoesNotExist()
    }

    @Test
    fun bigPond_saysHowManyAreNotDrawn() = runComposeUiTest {
        show(LotusGrowth(108L * 108 * 1_500, goldenFlowers = 0))
        onNodeWithText("and 1,470 more").assertExists()
    }

    @Test
    fun loading_showsOnlyTheBar() = runComposeUiTest {
        var isBack = false
        setContent { LotusScreen(LotusState(), {}, onBack = { isBack = true }) }
        onNodeWithTag(LotusTags.FLOWER).assertDoesNotExist()
        onNodeWithContentDescription("Back").performClick()
        assertTrue(isBack)
    }

    @Test
    fun withoutCounts_thereIsNothingToChoose() = runComposeUiTest {
        show(LotusGrowth(0, 0))
        onNodeWithTag(LotusTags.SOURCE).assertDoesNotExist()
    }

    @Test
    fun source_canBeACountOrAGroup() = runComposeUiTest {
        val start = Instant.fromEpochMilliseconds(0)
        val lotus = Lotus(
            LotusGrowth(108, 0),
            counts = listOf(Count(1, "Gayatri", 0, null, start)),
            groups = listOf(CountGroup(2, "Family", null, 10, null, start)),
        )
        var state by mutableStateOf(LotusState(lotus))
        val sent = mutableListOf<LotusIntent>()
        setContent { LotusScreen(state, sent::add) {} }
        onNodeWithText("Grows with: All japa").performClick()
        onNodeWithText("Gayatri").performClick()
        state = LotusState(lotus.copy(source = JapaSource.OfCount(1)))
        onNodeWithText("Grows with: Gayatri").performClick()
        onNodeWithText("Every mala of 108 chosen here", substring = true).assertExists()
        onNodeWithText("Family (group)").performClick()
        assertEquals<List<LotusIntent>>(
            listOf(LotusIntent.Choose(JapaSource.OfCount(1)), LotusIntent.Choose(JapaSource.OfGroup(2))),
            sent,
        )
    }

    @Test
    fun aFailedChoice_showsAMessage() = runComposeUiTest {
        setContent { LotusScreen(LotusState(hasError = true), {}, {}) }
        onNodeWithText("Couldn't save — please try again.").assertExists()
    }
}
