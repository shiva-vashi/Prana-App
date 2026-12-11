package com.shivavashi.prana

import android.app.Application
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.di.appModules
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.more.AppInfo
import com.shivavashi.prana.feature.counter.more.MoreTags
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

/** The real app — Koin graph, SQLite, navigation — driven end to end. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class AppNavigationTest {

    @Before
    fun startGraph() {
        RuntimeEnvironment.getApplication().deleteDatabase("prana.db")
        startKoin {
            androidContext(RuntimeEnvironment.getApplication())
            modules(appModules)
        }
    }

    @After
    fun stopGraph() = stopKoin()

    @Test
    fun app_startsOnCountListAndReportsLightTheme() = runComposeUiTest {
        var dark: Boolean? = null
        setContent { App(onDarkThemeChange = { dark = it }) }
        waitForIdle()
        onNodeWithTag(TestTags.NEW_COUNT).assertExists()
        assertEquals(false, dark)
    }

    @Test
    fun more_opensEachPageAndReturns() = runComposeUiTest {
        setContent { App() }
        onNodeWithTag(TestTags.MORE).performClick()
        onNodeWithTag(MoreTags.LIST).assertExists()

        onNodeWithTag(MoreTags.ABOUT).performClick()
        onNodeWithText("A simple, private japa counter.").assertExists()
        onNodeWithTag(MoreTags.VERSION).assertExists()
        onNodeWithContentDescription("Back").performClick()

        onNodeWithTag(MoreTags.PRIVACY).performClick()
        onNodeWithText("Last updated ${AppInfo.PRIVACY_UPDATED}").assertExists()
        onNodeWithContentDescription("Back").performClick()

        onNodeWithText("Open-source licences").performClick()
        onNodeWithText("${AppInfo.NAME} is built with these open-source libraries. Thank you to their authors.")
            .assertExists()
        onNodeWithContentDescription("Back").performClick()

        onNodeWithContentDescription("Back").performClick()
        onNodeWithTag(TestTags.NEW_COUNT).assertExists()
    }

    @Test
    fun newCount_opensCounterAndCountsATap() = runComposeUiTest {
        setContent { App() }
        onNodeWithTag(TestTags.NEW_COUNT).performClick()
        onNodeWithText("New count").performClick()
        waitUntil(timeoutMillis = 5_000) {
            onAllNodes(hasText("0")).fetchSemanticsNodes().isNotEmpty() &&
                onAllNodes(androidx.compose.ui.test.hasTestTag(TestTags.BIG_BUTTON)).fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithTag(TestTags.BIG_BUTTON).performClick()
        waitUntil(timeoutMillis = 5_000) {
            onAllNodes(androidx.compose.ui.test.hasTestTag(TestTags.COUNT) and hasText("1"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithTag(TestTags.BACK).performClick()
        onNodeWithTag(TestTags.LIST).performScrollToNode(hasText("1", substring = true))
    }
}
