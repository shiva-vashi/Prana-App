package com.shivavashi.prana.feature.counter

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import com.shivavashi.prana.designsystem.theme.PranaTheme
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class CounterScreenTest {

    private fun state(count: Int = 5) = CounterState(todayCount = count, dailyTarget = 108, isLoading = false)

    @Test
    fun plusEmitsIncrement() = runComposeUiTest {
        val intents = mutableListOf<CounterIntent>()
        setContent { PranaTheme { CounterScreen(state(), onIntent = { intents.add(it) }) } }

        onNodeWithTag(TestTags.INCREMENT).performClick()
        assertTrue(CounterIntent.Increment in intents)
    }

    @Test
    fun minusEmitsDecrement() = runComposeUiTest {
        val intents = mutableListOf<CounterIntent>()
        setContent {
            PranaTheme {
                CounterScreen(state().copy(selectedView = CounterView.REMOVE), onIntent = { intents.add(it) })
            }
        }

        onNodeWithTag(TestTags.DECREMENT).performClick()
        assertTrue(CounterIntent.Decrement in intents)
    }

    @Test
    fun navBarSwitchesView() = runComposeUiTest {
        val intents = mutableListOf<CounterIntent>()
        setContent { PranaTheme { CounterScreen(state(), onIntent = { intents.add(it) }) } }

        onNodeWithTag(TestTags.NAV_REMOVE).performClick()
        assertTrue(CounterIntent.SelectView(CounterView.REMOVE) in intents)
    }

    @Test
    fun resetTapRequestsConfirmation() = runComposeUiTest {
        val intents = mutableListOf<CounterIntent>()
        setContent {
            PranaTheme {
                CounterScreen(state().copy(selectedView = CounterView.HISTORY), onIntent = { intents.add(it) })
            }
        }

        onNodeWithTag(TestTags.RESET).performScrollTo().performClick()
        assertTrue(CounterIntent.Reset in intents)
    }

    @Test
    fun goalChipOpensSettings() = runComposeUiTest {
        val intents = mutableListOf<CounterIntent>()
        setContent {
            PranaTheme {
                CounterScreen(state().copy(selectedView = CounterView.HISTORY), onIntent = { intents.add(it) })
            }
        }

        onNodeWithTag(TestTags.SETTINGS).performClick()
        assertTrue(CounterIntent.OpenSettings in intents)
    }

    @Test
    fun tappingCountOpensDirectEntry() = runComposeUiTest {
        val intents = mutableListOf<CounterIntent>()
        setContent {
            PranaTheme {
                CounterScreen(state().copy(selectedView = CounterView.HISTORY), onIntent = { intents.add(it) })
            }
        }

        onNodeWithTag(TestTags.COUNT).performClick()
        assertTrue(CounterIntent.EditCount in intents)
    }

    @Test
    fun saveButtonVisibleWhenEditCountRequested() = runComposeUiTest {
        setContent {
            PranaTheme {
                CounterScreen(state().copy(showEditCount = true), onIntent = {})
            }
        }
        onNodeWithTag(TestTags.SAVE_COUNT).assertIsDisplayed()
    }

    @Test
    fun confirmButtonVisibleWhenDialogRequested() = runComposeUiTest {
        setContent {
            PranaTheme {
                CounterScreen(state().copy(showResetConfirm = true), onIntent = {})
            }
        }
        onNodeWithTag(TestTags.CONFIRM_RESET).assertIsDisplayed()
    }
}
