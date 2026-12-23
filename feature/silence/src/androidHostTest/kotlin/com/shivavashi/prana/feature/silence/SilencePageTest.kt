package com.shivavashi.prana.feature.silence

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.StateRestorationTester
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.SavedStateHandle
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.domain.usecase.CountThoughtUseCase
import com.shivavashi.prana.domain.usecase.DeleteSilenceUseCase
import com.shivavashi.prana.domain.usecase.EndSilenceUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.ObserveSilenceUseCase
import com.shivavashi.prana.domain.usecase.SaveSilenceUseCase
import com.shivavashi.prana.domain.usecase.StartSilenceUseCase
import com.shivavashi.prana.feature.silence.navigation.SilenceHost
import com.shivavashi.prana.testing.FakeClock
import com.shivavashi.prana.testing.FakeSettingsRepository
import com.shivavashi.prana.testing.FakeSilenceRepository
import kotlinx.datetime.LocalDate
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val SAVE_FAILED = "That could not be saved. Please try again."

/** The silence page with both of its ViewModels: one has the sitting, the other the form that closes it. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class SilencePageTest {

    private val repository = FakeSilenceRepository()
    private val settings = FakeSettingsRepository()
    private val today = LocalDate(2026, 12, 23)
    private val clock = FakeClock(today)
    private val sittingSaved = SavedStateHandle()
    private val formSaved = SavedStateHandle()
    private var sitting by mutableStateOf(newSitting())
    private var form by mutableStateOf(newForm())

    private fun newSitting() = SilenceViewModel(
        ObserveSilenceUseCase(repository),
        ObserveCounterSettingsUseCase(settings),
        StartSilenceUseCase(repository, { today }, clock),
        CountThoughtUseCase(repository, clock),
        EndSilenceUseCase(repository, clock),
        FakeSilenceAlarm(),
        clock,
        sittingSaved,
    )

    private fun newForm() = SilenceFormViewModel(
        ObserveSilenceUseCase(repository),
        SaveSilenceUseCase(repository),
        DeleteSilenceUseCase(repository),
        formSaved,
    )

    private fun ComposeUiTest.open(): StateRestorationTester = StateRestorationTester(this).also {
        it.setContent {
            PranaTheme { SilenceHost(onInsights = {}, onBack = {}, viewModel = sitting, formViewModel = form) }
        }
    }

    private fun ComposeUiTest.sitWithOneThought() {
        onNodeWithTag(SilenceTags.START).performClick()
        onNodeWithTag(SilenceTags.TAP_AREA).performClick()
        onNodeWithTag(SilenceTags.END).performClick()
    }

    @Test
    fun eachSitting_endsInItsOwnForm() = runComposeUiTest {
        open()
        sitWithOneThought()
        onNodeWithTag(SilenceTags.THOUGHTS).assertTextContains("1")
        onNodeWithTag(SilenceTags.THOUGHTS + SilenceTags.MORE).performClick()
        onNodeWithTag(SilenceTags.NOTE).performTextReplacement("calm")
        onNodeWithTag(SilenceTags.SAVE).performClick()
        assertEquals(2 to "calm", repository.sessions.value.single().run { thoughts to note })

        sitWithOneThought()
        onNodeWithTag(SilenceTags.THOUGHTS).assertTextContains("1")
        onNodeWithText("calm").assertDoesNotExist()
    }

    @Test
    fun theForm_isThereAgainAfterTheSystemClosedTheApp() = runComposeUiTest {
        val page = open()
        sitWithOneThought()
        onNodeWithTag(SilenceTags.ATTEMPTS).performTextReplacement("4")
        onNodeWithTag(SilenceTags.NOTE).performTextReplacement("wind & rain")
        // New ViewModels, which get what the old ones saved.
        sitting = newSitting()
        form = newForm()
        page.emulateSaveAndRestore()
        onNodeWithTag(SilenceTags.THOUGHTS).assertTextContains("1")
        onNodeWithTag(SilenceTags.ATTEMPTS).assertTextContains("4")
        onNodeWithTag(SilenceTags.NOTE).assertTextContains("wind & rain")
    }

    @Test
    fun errorsOfBoth_areOneMessage() = runComposeUiTest {
        open()
        waitForIdle()
        repository.failWrites = true
        mainClock.autoAdvance = false
        sitting.onIntent(SilenceIntent.Start)
        mainClock.advanceTimeBy(500)
        // Over meanwhile, but its form can't be saved either.
        repository.sessions.value = listOf(ENDED)
        mainClock.advanceTimeBy(500)
        form.onIntent(SilenceFormIntent.Save)
        mainClock.advanceTimeBy(500)
        assertTrue(sitting.state.value.hasError && form.state.value.hasError)
        onAllNodesWithText(SAVE_FAILED).assertCountEquals(1)

        mainClock.autoAdvance = true
        waitUntil(timeoutMillis = 10_000) { !sitting.state.value.hasError }
        waitForIdle()
        assertFalse(form.state.value.hasError)
        onNodeWithText(SAVE_FAILED).assertDoesNotExist()
    }
}
