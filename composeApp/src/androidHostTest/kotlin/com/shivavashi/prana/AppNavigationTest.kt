package com.shivavashi.prana

import android.app.Application
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.di.appModules
import com.shivavashi.prana.feature.breath.BreathTags
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.more.AppInfo
import com.shivavashi.prana.feature.counter.more.MoreTags
import com.shivavashi.prana.feature.counter.reminder.ReminderController
import com.shivavashi.prana.feature.counter.reminder.ReminderTags
import com.shivavashi.prana.feature.lotus.LotusTags
import com.shivavashi.prana.feature.sankalpa.SankalpaTags
import com.shivavashi.prana.feature.silence.SilenceAlarm
import com.shivavashi.prana.feature.silence.SilenceTags
import com.shivavashi.prana.feature.widget.GitaVerse
import com.shivavashi.prana.feature.widget.GitaWidgetController
import com.shivavashi.prana.feature.widget.GitaWidgetSettings
import com.shivavashi.prana.feature.widget.WidgetTags
import com.shivavashi.prana.home.HomeTags
import com.shivavashi.prana.model.Reminder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.loadKoinModules
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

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
            modules(
                appModules + module {
                    single<ReminderController> { StubReminderController() }
                    single<SilenceAlarm> { StubSilenceAlarm() }
                },
            )
        }
    }

    @After
    fun stopGraph() = stopKoin()

    /** Scrolls first: the grid only builds the tiles that fit. */
    private fun ComposeUiTest.openTile(key: String) {
        onNodeWithTag(HomeTags.GRID).performScrollToNode(hasTestTag(HomeTags.TILE_PREFIX + key))
        onNodeWithTag(HomeTags.TILE_PREFIX + key).performClick()
    }

    private fun ComposeUiTest.openJapa() {
        onNodeWithTag(HomeTags.TILE_PREFIX + "japa").performClick()
        onNodeWithTag(TestTags.NEW_COUNT).assertExists()
    }

    @Test
    fun app_startsOnHomeAndReportsLightTheme() = runComposeUiTest {
        var dark: Boolean? = null
        setContent { App(onDarkThemeChange = { dark = it }) }
        waitForIdle()
        onNodeWithTag(HomeTags.GRID).assertExists()
        onNodeWithTag(HomeTags.TILE_PREFIX + "japa").assertExists()
        onNodeWithTag(HomeTags.TILE_PREFIX + "breath").assertExists()
        // No platform widget controller is bound here, so there is no widget tile.
        onNodeWithTag(HomeTags.TILE_PREFIX + "widget").assertDoesNotExist()
        assertEquals(false, dark)
    }

    @Test
    fun home_japaTileOpensListAndBackReturnsHome() = runComposeUiTest {
        setContent { App() }
        openJapa()
        onNodeWithTag(TestTags.BACK).performClick()
        onNodeWithTag(HomeTags.GRID).assertExists()
    }

    @Test
    fun home_moreTileOpensMore() = runComposeUiTest {
        setContent { App() }
        openTile("more")
        onNodeWithTag(MoreTags.LIST).assertExists()
        onNodeWithContentDescription("Back").performClick()
        onNodeWithTag(HomeTags.GRID).assertExists()
    }

    @Test
    fun home_breathTileOpensTheTimer() = runComposeUiTest {
        setContent { App() }
        openTile("breath")
        onNodeWithTag(BreathTags.START).performClick()
        onNodeWithTag(BreathTags.PHASE).assertExists()
        onNodeWithContentDescription("Back").performClick()
        onNodeWithTag(HomeTags.GRID).assertExists()
    }

    @Test
    fun home_sankalpaTileOpensTheVowsAndANewOne() = runComposeUiTest {
        setContent { App() }
        openTile("sankalpa")
        onNodeWithTag(SankalpaTags.LIST).assertExists()
        onNodeWithTag(SankalpaTags.NEW).performClick()
        onNodeWithTag(SankalpaTags.NAME).assertExists()
        onNodeWithContentDescription("Back").performClick()
        onNodeWithTag(SankalpaTags.LIST).assertExists()
    }

    @Test
    fun home_silenceTile_sitsSavesTheFormAndShowsItInInsights() = runComposeUiTest {
        setContent { App() }
        openTile("silence")
        fun click(tag: String) {
            waitUntil(timeoutMillis = 5_000) { onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }
            onNodeWithTag(tag).performClick()
        }
        click(SilenceTags.START)
        click(SilenceTags.END)
        click(SilenceTags.THOUGHTS + SilenceTags.MORE)
        click(SilenceTags.SAVE)
        waitUntil(timeoutMillis = 5_000) {
            onAllNodes(hasTestTag(SilenceTags.START)).fetchSemanticsNodes().isNotEmpty()
        }
        click(SilenceTags.INSIGHTS)
        waitUntil(timeoutMillis = 5_000) {
            onAllNodes(hasTestTag(SilenceTags.CHART)).fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithTag(SilenceTags.INSIGHTS_LIST).performScrollToNode(hasTestTag(SilenceTags.ROW_PREFIX + 1))
        onNodeWithText("Thoughts: 1 · Attempts: 0").assertExists()
    }

    @Test
    fun home_lotusTileOpensThePond() = runComposeUiTest {
        setContent { App() }
        openTile("lotus")
        waitUntil(timeoutMillis = 5_000) {
            onAllNodes(hasTestTag(LotusTags.POND)).fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithContentDescription("Back").performClick()
        onNodeWithTag(HomeTags.GRID).assertExists()
    }

    @Test
    fun home_widgetTileOpensWidgetPageWhenPlatformHasWidget() = runComposeUiTest {
        loadKoinModules(module { single<GitaWidgetController> { StubWidgetController() } })
        setContent { App() }
        openTile("widget")
        onNodeWithTag(WidgetTags.PREVIEW).assertExists()
        waitUntil(timeoutMillis = 5_000) {
            onAllNodes(hasText("Bhagavad Gita 2.47")).fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithContentDescription("Back").performClick()
        onNodeWithTag(HomeTags.GRID).assertExists()
    }

    @Test
    fun more_opensEachPageAndReturns() = runComposeUiTest {
        setContent { App() }
        openJapa()
        onNodeWithTag(TestTags.MORE).performClick()
        onNodeWithTag(MoreTags.LIST).assertExists()

        onNodeWithTag(MoreTags.LIST).performScrollToNode(hasTestTag(MoreTags.ABOUT))
        onNodeWithTag(MoreTags.ABOUT).performClick()
        onNodeWithText("A simple, private japa counter.").assertExists()
        onNodeWithTag(MoreTags.VERSION).assertExists()
        onNodeWithContentDescription("Back").performClick()

        onNodeWithTag(MoreTags.LIST).performScrollToNode(hasTestTag(MoreTags.REMINDER))
        onNodeWithTag(MoreTags.REMINDER).performClick()
        waitUntil(timeoutMillis = 5_000) {
            onAllNodes(hasTestTag(ReminderTags.ADD)).fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithContentDescription("Back").performClick()

        onNodeWithTag(MoreTags.BACKUP).performClick()
        onNodeWithTag(TestTags.BACKUP_SAVE).assertExists()
        onNodeWithContentDescription("Back").performClick()

        onNodeWithTag(MoreTags.LIST).performScrollToNode(hasTestTag(MoreTags.PRIVACY))
        onNodeWithTag(MoreTags.PRIVACY).performClick()
        onNodeWithText("Last updated ${AppInfo.PRIVACY_UPDATED}").assertExists()
        onNodeWithContentDescription("Back").performClick()

        onNodeWithTag(MoreTags.LIST).performScrollToNode(hasText("Open-source licences"))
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
        openJapa()
        onNodeWithTag(TestTags.NEW_COUNT).performClick()
        onNodeWithText("New count").performClick()
        waitUntil(timeoutMillis = 5_000) {
            onAllNodes(hasText("0")).fetchSemanticsNodes().isNotEmpty() &&
                onAllNodes(hasTestTag(TestTags.BIG_BUTTON)).fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithTag(TestTags.BIG_BUTTON).performClick()
        waitUntil(timeoutMillis = 5_000) {
            onAllNodes(hasTestTag(TestTags.COUNT) and hasText("1"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithTag(TestTags.BACK).performClick()
        onNodeWithTag(TestTags.LIST).performScrollToNode(hasText("1", substring = true))
    }

    @Test
    fun countInsights_openFromTheCounterAndTheRowMenu() = runComposeUiTest {
        setContent { App() }
        openJapa()
        onNodeWithTag(TestTags.NEW_COUNT).performClick()
        onNodeWithText("New count").performClick()
        waitUntil(timeoutMillis = 5_000) {
            onAllNodes(hasTestTag(TestTags.BIG_BUTTON)).fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithTag(TestTags.BIG_BUTTON).performClick()

        onNodeWithContentDescription("Insights").performClick()
        waitUntil(timeoutMillis = 5_000) {
            onAllNodes(hasText("Current streak")).fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithContentDescription("Back").performClick()

        onNodeWithTag(TestTags.BACK).performClick()
        onNodeWithTag(TestTags.ROW_MENU).performClick()
        onNodeWithText("Insights").performClick()
        onNodeWithTag(TestTags.INSIGHTS).assertExists()
        onNodeWithContentDescription("Back").performClick()
        onNodeWithTag(TestTags.LIST).assertExists()
    }
}

/** A reminder that is allowed and schedules nothing. */
private class StubReminderController : ReminderController {
    override suspend fun isAllowed() = true
    override val skipsKeptDays = true
    override val limitsRepeats = false
    override suspend fun schedule(reminder: Reminder) = Unit
    override suspend fun cancel(id: Long) = Unit
}

/** A widget controller with one verse, standing in for the Android one. */
private class StubWidgetController : GitaWidgetController {
    override val settings: StateFlow<GitaWidgetSettings> = MutableStateFlow(GitaWidgetSettings())
    override suspend fun updateSettings(change: (GitaWidgetSettings) -> GitaWidgetSettings) = Unit
    override suspend fun currentVerse() = GitaVerse(2, 47, "You have a right to your actions.")
    override suspend fun nextVerse() = currentVerse()
    override fun canAddToHomeScreen() = false
    override fun isOnHomeScreen() = false
    override fun requestAddToHomeScreen() = false
}

private class StubSilenceAlarm : SilenceAlarm {
    override suspend fun isAllowed() = true
    override fun isExact() = true
    override fun openExactSettings() = Unit
    override suspend fun schedule(at: Instant) = Unit
    override suspend fun ring() = Unit
    override suspend fun stop() = Unit
}
