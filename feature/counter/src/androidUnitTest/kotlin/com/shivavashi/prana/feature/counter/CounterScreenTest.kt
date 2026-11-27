package com.shivavashi.prana.feature.counter

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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

    @Test
    fun rendersCountAndEmitsIncrement() = runComposeUiTest {
        val intents = mutableListOf<CounterIntent>()
        setContent {
            PranaTheme {
                CounterScreen(
                    state = CounterState(todayCount = 5, isLoading = false),
                    onIntent = { intents.add(it) },
                )
            }
        }

        onNodeWithTag(TestTags.COUNT).assertTextEquals("5")
        onNodeWithTag(TestTags.INCREMENT).performClick()

        assertTrue(CounterIntent.Increment in intents)
    }

    @Test
    fun resetTapRequestsConfirmation() = runComposeUiTest {
        val intents = mutableListOf<CounterIntent>()
        setContent {
            PranaTheme {
                CounterScreen(
                    state = CounterState(todayCount = 3, isLoading = false),
                    onIntent = { intents.add(it) },
                )
            }
        }

        onNodeWithTag(TestTags.RESET).performClick()
        assertTrue(CounterIntent.Reset in intents)
    }

    @Test
    fun confirmButtonVisibleWhenDialogRequested() = runComposeUiTest {
        setContent {
            PranaTheme {
                CounterScreen(
                    state = CounterState(todayCount = 3, isLoading = false, showResetConfirm = true),
                    onIntent = {},
                )
            }
        }

        onNodeWithTag(TestTags.CONFIRM_RESET).assertIsDisplayed()
    }
}
