package com.shivavashi.prana.feature.counter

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
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.SavedStateHandle
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.common.UiError
import com.shivavashi.prana.feature.counter.detail.CountGroupsIntent
import com.shivavashi.prana.feature.counter.detail.CountGroupsViewModel
import com.shivavashi.prana.feature.counter.detail.CounterDialog
import com.shivavashi.prana.feature.counter.detail.CounterIntent
import com.shivavashi.prana.feature.counter.detail.CounterViewModel
import com.shivavashi.prana.feature.counter.navigation.CounterHost
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.testing.FakeClock
import com.shivavashi.prana.testing.FakeCountsRepository
import com.shivavashi.prana.testing.FakeGroupsRepository
import com.shivavashi.prana.testing.FakeSettingsRepository
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val SAVE_FAILED = "Couldn't save"

/** The counter page with both of its ViewModels: one counts, the other changes the count's groups. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Robolectric never settles a text field in a dialog on a taller screen.
@Config(sdk = [34], qualifiers = "w320dp-h470dp")
class CounterPageTest {

    private val counts = FakeCountsRepository()
    private val groups = FakeGroupsRepository(counts)
    private val settings = FakeSettingsRepository()
    private val currentDay = CurrentDay(FakeClock(LocalDate(2026, 12, 23))) { TimeZone.UTC }
    private val feature = CounterFeature(counts, groups, settings, currentDay)
    private val saved = SavedStateHandle()
    private var counter: CounterViewModel by mutableStateOf(feature.counter(1, saved))
    private var countGroups: CountGroupsViewModel by mutableStateOf(feature.countGroups(1))

    init {
        runBlocking {
            counts.create("Gayatri", null)
            settings.update { CounterSettings(sound = false, haptics = false) }
        }
    }

    private fun ComposeUiTest.open(): StateRestorationTester = StateRestorationTester(this).also {
        it.setContent {
            PranaTheme {
                CounterHost(1, onBack = {}, onOpenInsights = {}, viewModel = counter, groupsViewModel = countGroups)
            }
        }
    }

    private fun ComposeUiTest.typeNewGroup() {
        onNodeWithTag(TestTags.SETTINGS).performClick()
        onNodeWithText("Groups", substring = true).performScrollTo().performClick()
        onNodeWithTag(TestTags.NEW_GROUP_FROM_COUNT).performScrollTo().performClick()
        onNodeWithTag(TestTags.GROUP_NAME).performTextReplacement("Shravan")
        onNodeWithTag(TestTags.GROUP_TARGET).performTextReplacement("5000")
    }

    @Test
    fun aNewGroup_closesItsFormAndShowsOnTheCounter() = runComposeUiTest {
        open()
        typeNewGroup()
        onNodeWithTag(TestTags.CONFIRM).performClick()
        onNodeWithTag(TestTags.GROUP_NAME).assertDoesNotExist()
        onNodeWithText("Shravan", substring = true).assertExists()
        assertNull(feature.counter(1, saved).state.value.dialog, "the form would open again")
    }

    @Test
    fun aGroupThatCannotBeSaved_closesItsFormAndSaysSo() = runComposeUiTest {
        open()
        typeNewGroup()
        groups.failWrites = true
        onNodeWithTag(TestTags.CONFIRM).performClick()
        onNodeWithTag(TestTags.GROUP_NAME).assertDoesNotExist()
        onNodeWithText(SAVE_FAILED, substring = true).assertExists()
    }

    @Test
    fun theGroupForm_isThereAgainAfterTheSystemClosedTheApp() = runComposeUiTest {
        val page = open()
        typeNewGroup()
        // New ViewModels, which get what the old ones saved.
        counter = feature.counter(1, saved)
        countGroups = feature.countGroups(1)
        page.emulateSaveAndRestore()
        assertEquals(CounterDialog.NewGroup, counter.state.value.dialog)
        onNodeWithTag(TestTags.GROUP_NAME).assertTextContains("Shravan")
        onNodeWithTag(TestTags.GROUP_TARGET).assertTextContains("5000")
        onNodeWithTag(TestTags.CONFIRM).performClick()
        assertEquals(listOf("Shravan"), groups.groups.map { it.name })
    }

    @Test
    fun errorsOfBoth_areOneMessage() = runComposeUiTest {
        open()
        waitForIdle()
        counts.failWrites = true
        groups.failWrites = true
        mainClock.autoAdvance = false
        counter.onIntent(CounterIntent.Increment)
        countGroups.onIntent(CountGroupsIntent.SaveGroups(setOf(1)))
        assertEquals(UiError.Storage to UiError.Storage, counter.state.value.error to countGroups.state.value.error)
        mainClock.advanceTimeBy(1_000)
        onAllNodesWithText(SAVE_FAILED, substring = true).assertCountEquals(1)

        mainClock.autoAdvance = true
        waitUntil(timeoutMillis = 10_000) { counter.state.value.error == null }
        assertNull(countGroups.state.value.error)
        waitForIdle()
        onNodeWithText(SAVE_FAILED, substring = true).assertDoesNotExist()
    }
}
