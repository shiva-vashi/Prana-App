package com.shivavashi.prana.feature.backup

import android.app.Application
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.domain.usecase.CleanupUseCases
import com.shivavashi.prana.feature.backup.cleanup.CleanupContent
import com.shivavashi.prana.feature.backup.cleanup.CleanupIntent
import com.shivavashi.prana.feature.backup.cleanup.CleanupMessage
import com.shivavashi.prana.feature.backup.cleanup.CleanupState
import com.shivavashi.prana.feature.backup.cleanup.CleanupTags
import com.shivavashi.prana.feature.backup.cleanup.CleanupViewModel
import com.shivavashi.prana.model.CleanupAmounts
import com.shivavashi.prana.model.CleanupPart
import com.shivavashi.prana.testing.FakeCleanupRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The clean-up page: nothing goes unless it was ticked and the last question agreed to. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class CleanupTest {

    private val repository = FakeCleanupRepository()
    private val amounts = CleanupAmounts(12, 2, 1, 40, 3, 5, 1_080, 1)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = CleanupViewModel(CleanupUseCases(repository))
    private suspend fun CleanupViewModel.now() = state.first { it.amounts != null }

    @Test
    fun nothingIsTickedAtFirst_andNothingCanBeErased() = runTest {
        val viewModel = viewModel()
        assertEquals(emptySet(), viewModel.now().chosen)
        assertFalse(viewModel.now().canErase)
        viewModel.onIntent(CleanupIntent.Ask)
        assertFalse(viewModel.now().isAsking)
        viewModel.onIntent(CleanupIntent.Erase)
        assertNull(repository.erased)
    }

    @Test
    fun onlyWhatIsTickedIsErased_andOnlyAfterTheQuestion() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(CleanupIntent.Choose(CleanupPart.SILENCE, true))
        viewModel.onIntent(CleanupIntent.Choose(CleanupPart.LOTUS, true))
        viewModel.onIntent(CleanupIntent.Choose(CleanupPart.LOTUS, false))
        viewModel.onIntent(CleanupIntent.Erase)
        assertNull(repository.erased, "not asked yet")

        viewModel.onIntent(CleanupIntent.Ask)
        assertTrue(viewModel.now().isAsking)
        viewModel.onIntent(CleanupIntent.Cancel)
        viewModel.onIntent(CleanupIntent.Erase)
        assertNull(repository.erased, "cancelled")

        viewModel.onIntent(CleanupIntent.Ask)
        viewModel.onIntent(CleanupIntent.Erase)
        assertEquals(setOf(CleanupPart.SILENCE), repository.erased)
        assertEquals(CleanupMessage.ERASED, viewModel.now().message)
        assertEquals(emptySet(), viewModel.now().chosen)
        viewModel.onIntent(CleanupIntent.MessageShown)
        assertNull(viewModel.now().message)
    }

    @Test
    fun everything_ticksAndUnticksEveryBox() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(CleanupIntent.ChooseEverything(true))
        assertEquals(CleanupPart.entries.toSet(), viewModel.now().chosen)
        assertTrue(viewModel.now().isEverything)
        viewModel.onIntent(CleanupIntent.Choose(CleanupPart.SETTINGS, false))
        assertFalse(viewModel.now().isEverything)
        viewModel.onIntent(CleanupIntent.ChooseEverything(false))
        assertEquals(emptySet(), viewModel.now().chosen)
    }

    @Test
    fun aFailure_keepsTheTicks() = runTest {
        repository.failWrites = true
        val viewModel = viewModel()
        viewModel.onIntent(CleanupIntent.Choose(CleanupPart.COUNTS, true))
        viewModel.onIntent(CleanupIntent.Ask)
        viewModel.onIntent(CleanupIntent.Erase)
        assertEquals(CleanupMessage.FAILED, viewModel.now().message)
        assertEquals(setOf(CleanupPart.COUNTS), viewModel.now().chosen)
        assertTrue(viewModel.now().canErase)
    }

    @Test
    fun page_saysHowMuchThereIs_andHandsOnEveryTap() = runComposeUiTest {
        val intents = mutableListOf<CleanupIntent>()
        var backUps = 0
        val state = CleanupState(amounts, chosen = setOf(CleanupPart.COUNTS))
        setContent { CleanupContent(state, { intents += it }, onBackUp = { backUps++ }, onBack = {}) }
        fun row(tag: String) = onNodeWithTag(CleanupTags.LIST).performScrollToNode(hasTestTag(tag))
            .let { onNodeWithTag(tag, useUnmergedTree = false) }

        row(CleanupTags.BACK_UP).performClick()
        assertEquals(1, backUps)
        row(CleanupTags.EVERYTHING).assertIsOff().performClick()
        row(CleanupTags.part(CleanupPart.COUNTS)).assertIsOn().performClick()
        row(CleanupTags.part(CleanupPart.LOTUS)).assertIsOff().performClick()
        listOf("12 counts, 2 groups", "1 count", "40 days", "3 sankalpas", "5 silences", "1,080 japa", "1 reminder")
            .forEach { onNodeWithText(it).assertExists() }
        row(CleanupTags.ERASE).assertIsEnabled().performClick()
        val expected = listOf(
            CleanupIntent.ChooseEverything(true),
            CleanupIntent.Choose(CleanupPart.COUNTS, false),
            CleanupIntent.Choose(CleanupPart.LOTUS, true),
            CleanupIntent.Ask,
        )
        assertEquals(expected, intents)
    }

    @Test
    fun page_withNothingTicked_hasNoErase() = runComposeUiTest {
        setContent { CleanupContent(CleanupState(amounts), {}, onBackUp = {}, onBack = {}) }
        onNodeWithTag(CleanupTags.LIST).performScrollToNode(hasTestTag(CleanupTags.ERASE))
        onNodeWithTag(CleanupTags.ERASE).assertIsNotEnabled()
    }

    @Test
    fun theQuestion_namesExactlyWhatWillGo() = runComposeUiTest {
        val intents = mutableListOf<CleanupIntent>()
        val chosen = setOf(CleanupPart.SETTINGS, CleanupPart.COUNTS)
        setContent { CleanupContent(CleanupState(amounts, chosen, isAsking = true), { intents += it }, {}, {}) }
        val body = "Counts and groups (12 counts, 2 groups)\nSettings and shortcuts\n\nThis can’t be undone."
        onNodeWithText(body).assertExists()
        onNodeWithText("Cancel").performClick()
        onNodeWithTag(CleanupTags.CONFIRM).performClick()
        assertEquals(listOf(CleanupIntent.Cancel, CleanupIntent.Erase), intents)
    }

    @Test
    fun page_saysWhatHappened() = runComposeUiTest {
        setContent { CleanupContent(CleanupState(amounts, message = CleanupMessage.FAILED), {}, {}, {}) }
        onNodeWithText("Couldn’t erase. Nothing was changed.").assertExists()
    }
}
