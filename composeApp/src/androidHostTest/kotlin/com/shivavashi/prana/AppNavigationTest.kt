package com.shivavashi.prana

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.designsystem.PageIcons
import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.di.appModules
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.domain.repository.GroupsRepository
import com.shivavashi.prana.domain.repository.VowsRepository
import com.shivavashi.prana.domain.usecase.TodayProvider
import com.shivavashi.prana.feature.backup.BackupTags
import com.shivavashi.prana.feature.backup.cleanup.CleanupTags
import com.shivavashi.prana.feature.breath.BreathTags
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.groups.IncomingGroupLinks
import com.shivavashi.prana.feature.crash.CrashReports
import com.shivavashi.prana.feature.lotus.LotusTags
import com.shivavashi.prana.feature.reminder.ReminderController
import com.shivavashi.prana.feature.reminder.ReminderTags
import com.shivavashi.prana.feature.sankalpa.SankalpaTags
import com.shivavashi.prana.feature.sankalpa.navigation.EditVowRoute
import com.shivavashi.prana.feature.settings.AppInfo
import com.shivavashi.prana.feature.settings.MoreTags
import com.shivavashi.prana.feature.shortcuts.ShortcutsTags
import com.shivavashi.prana.feature.shortcuts.navigation.EditShortcutsRoute
import com.shivavashi.prana.feature.silence.SilenceAlarm
import com.shivavashi.prana.feature.silence.SilenceTags
import com.shivavashi.prana.feature.widget.HomeShortcut
import com.shivavashi.prana.feature.widget.IncomingShortcuts
import com.shivavashi.prana.feature.widget.Shortcut
import com.shivavashi.prana.feature.widget.homeShortcutId
import com.shivavashi.prana.feature.widget.icon
import com.shivavashi.prana.feature.widget.label
import com.shivavashi.prana.home.HomeTags
import com.shivavashi.prana.model.GroupInput
import com.shivavashi.prana.model.Vow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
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
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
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

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    /** The app on a phone that the test can leave and come back to. */
    private fun ComposeUiTest.setAppContent(): TestLifecycle {
        val phone = runOnUiThread { TestLifecycle() }
        setContent { CompositionLocalProvider(LocalLifecycleOwner provides phone) { App() } }
        return phone
    }

    private fun ComposeUiTest.openJapa() {
        onNodeWithTag(HomeTags.TILE_PREFIX + "japa").performClick()
        onNodeWithTag(TestTags.NEW_COUNT).assertExists()
    }

    @Test
    fun app_startsOnHomeAndReportsLightTheme() = runComposeUiTest {
        var dark: Boolean? = null
        setContent { App(onDarkThemeChange = { dark = it }) }
        waitUntil(timeoutMillis = 5_000) { exists(ShortcutsTags.ROW) }
        onNodeWithTag(HomeTags.GRID).assertExists()
        onNodeWithTag(HomeTags.TILE_PREFIX + "japa").assertExists()
        // The shortcuts load after the first frame and can push this tile off a small screen.
        onNodeWithTag(HomeTags.GRID).performScrollToNode(hasTestTag(HomeTags.TILE_PREFIX + "breath"))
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
    fun aDoubleTap_opensThePageOnce() = runComposeUiTest {
        setAppContent()
        onNodeWithTag(HomeTags.TILE_PREFIX + "japa")
            .performSemanticsAction(SemanticsActions.OnClick) { tap -> assertTrue(tap() && tap()) }
        onNodeWithTag(TestTags.BACK).performClick()
        onNodeWithTag(HomeTags.GRID).assertExists()
    }

    @Test
    fun home_showsTodayAndTheLastCount() = runComposeUiTest {
        val koin = GlobalContext.get()
        runBlocking {
            val counts = koin.get<CountsRepository>()
            val id = (counts.create("Gayatri", goal = 1080) as Outcome.Success).value
            counts.adjust(id, 216)
            val vow = Vow(0, "Diwali", "", listOf("Lamp", "Prayer"), 21, koin.get<TodayProvider>().today(), false)
            val vowId = (koin.get<VowsRepository>().create(vow) as Outcome.Success).value
            koin.get<VowsRepository>().setDone(vowId, vow.startDay, 0, isDone = true)
        }
        setContent { App() }
        val lastCount = ShortcutsTags.HOME_PREFIX + "japa.last"
        waitUntil(timeoutMillis = 5_000) { exists(lastCount) }
        onNodeWithTag(lastCount).assertIsDisplayed()
        onNodeWithText("Gayatri", substring = true).assertExists()
        onNodeWithText("216 today · 2 malas", substring = true).assertExists()
        onNodeWithText("1 action left today", substring = true).assertExists()

        onNodeWithTag(lastCount).performClick()
        waitUntil(timeoutMillis = 5_000) { exists(TestTags.BIG_BUTTON) }
        onNodeWithTag(TestTags.BACK).performClick()
        onNodeWithTag(HomeTags.GRID).assertExists()
    }

    @Test
    fun aCountThatReachedItsGoalFromAShortcut_locksBackOnHome() = runComposeUiTest {
        val counts = GlobalContext.get().get<CountsRepository>()
        val id = runBlocking {
            (counts.create("Gayatri", goal = 2) as Outcome.Success).value.also { counts.adjust(it, 1) }
        }
        fun count() = runBlocking { counts.observeCount(id).first()!! }
        setContent { App() }
        val lastCount = ShortcutsTags.HOME_PREFIX + "japa.last"
        waitUntil(timeoutMillis = 5_000) { exists(lastCount) }
        onNodeWithTag(lastCount).performClick()
        waitUntil(timeoutMillis = 5_000) { exists(TestTags.BIG_BUTTON) }
        onNodeWithTag(TestTags.BIG_BUTTON).performClick()
        waitUntil(timeoutMillis = 5_000) { count().isGoalReached }
        assertFalse(count().isCompleted)

        onNodeWithTag(TestTags.BACK).performClick()
        waitUntil(timeoutMillis = 5_000) { count().isCompleted }
    }

    @Test
    fun aShortcutChosenOnTheEditPage_opensFromHome_andAPausedOmGoesOnFromTheWidget() = runComposeUiTest {
        setContent { App() }
        waitUntil(timeoutMillis = 5_000) { exists(HomeTags.GRID) }
        openTile("more")
        onNodeWithTag(MoreTags.LIST).performScrollToNode(hasTestTag(MoreTags.SHORTCUTS))
        onNodeWithTag(MoreTags.SHORTCUTS).performClick()
        waitUntil(timeoutMillis = 5_000) { exists(ShortcutsTags.LIST) }
        val breathe = ShortcutsTags.GROUP_PREFIX + "breath_title"
        onNodeWithTag(ShortcutsTags.LIST).performScrollToNode(hasTestTag(breathe))
        onNodeWithTag(breathe).performClick()
        val om = "breathe:OM"
        onNodeWithTag(ShortcutsTags.LIST).performScrollToNode(hasTestTag(ShortcutsTags.CHOICE_PREFIX + om))
        onNodeWithTag(ShortcutsTags.CHOICE_PREFIX + om).performClick()
        onNodeWithContentDescription("Back").performClick()
        waitUntil(timeoutMillis = 5_000) { exists(MoreTags.LIST) }
        onNodeWithContentDescription("Back").performClick()
        waitUntil(timeoutMillis = 5_000) { exists(HomeTags.GRID) }
        // The way to More scrolled the shortcuts away.
        onNodeWithTag(HomeTags.GRID).performScrollToIndex(0)
        waitUntil(timeoutMillis = 5_000) { exists(ShortcutsTags.HOME_PREFIX + om) }
        onNodeWithTag(ShortcutsTags.HOME_PREFIX + om).performClick()
        waitUntil(timeoutMillis = 5_000) { exists(BreathTags.OM_SECONDS_PREFIX + 14) }
        onNodeWithTag(BreathTags.START).performClick()
        onNodeWithTag(BreathTags.PAUSE).performClick()

        runOnIdle { GlobalContext.get().get<IncomingShortcuts>().offer(Shortcut.BREATHE) }
        waitForIdle()
        onNodeWithText("Paused").assertExists()
    }

    @Test
    fun touchingAndHoldingAShortcut_opensTheEditPage_andBackReturnsHome() = runComposeUiTest {
        setContent { App() }
        waitUntil(timeoutMillis = 5_000) { exists(ShortcutsTags.HOME_PREFIX + "reminders") }
        onNodeWithTag(ShortcutsTags.HOME_PREFIX + "reminders").performTouchInput { longClick() }
        waitUntil(timeoutMillis = 5_000) { exists(ShortcutsTags.LIST) }
        onNodeWithContentDescription("Back").performClick()
        waitUntil(timeoutMillis = 5_000) { exists(HomeTags.GRID) }
    }

    /** A new page needs a decision: offer it in its feature's `ShortcutSource`, or list it here. */
    @Test
    fun everyPage_canBeAShortcutOrIsLeftOutOnPurpose() = runComposeUiTest {
        val koin = GlobalContext.get()
        koin.get<CrashReports>().record(IllegalStateException())
        koin.get<CrashReports>().load()
        val offered = runBlocking {
            val count = (koin.get<CountsRepository>().create("Gayatri", goal = null) as Outcome.Success).value
            koin.get<GroupsRepository>().create(GroupInput("Family", null, 108, null, setOf(count)))
            val vow = Vow(0, "Diwali", "", listOf("Lamp"), 21, koin.get<TodayProvider>().today(), false)
            koin.get<VowsRepository>().create(vow)
            koin.getAll<ShortcutSource>().flatMap { it.observe().first() }
        }
        lateinit var navController: NavHostController
        setContent {
            navController = rememberNavController()
            AppNavHost(navController)
        }
        waitForIdle()
        // A vow is edited from its opened card, which has a shortcut.
        val leftOut = setOf(
            HomeRoute::class,
            EditShortcutsRoute::class,
            EditVowRoute::class,
        )
        val pages = navController.graph.map { it.route.orEmpty().substringBefore('?').substringBefore('/') }.toSet()
        val covered = (offered.map { it.route::class } + leftOut).map { it.qualifiedName.orEmpty() }.toSet()
        assertEquals(pages, covered)

        val ids = offered.map { it.id }
        assertEquals(ids.distinct(), ids)
        // What a backup file accepts.
        assertEquals(emptyList(), ids.filterNot(Regex("[A-Za-z0-9.:_-]{1,100}")::matches))
        // The widget saves an icon's name and finds it again in PageIcons.
        assertEquals(emptyList(), offered.filterNot { PageIcons.named(it.icon.name) === it.icon }.map { it.id })
    }

    /** The widget has its own copy of the names, because a launcher can't read those of Home. */
    private fun assertTheWidgetMatchesHome() = runComposeUiTest {
        setContent { App() }
        waitUntil(timeoutMillis = 5_000) { exists(HomeTags.TILE_PREFIX + "more") }
        val isTile = SemanticsMatcher("is a tile") {
            it.config.getOrNull(SemanticsProperties.TestTag).orEmpty().startsWith(HomeTags.TILE_PREFIX)
        }
        val tiles = onAllNodes(isTile).fetchSemanticsNodes().map { tile ->
            tile.config[SemanticsProperties.Text].first().text
        }
        val context = RuntimeEnvironment.getApplication()
        val buttons = Shortcut.entries.map { context.getString(it.label) }
        // Home can have tiles that the widget doesn't offer, such as More.
        assertEquals(buttons, tiles.filter { it in buttons }, "Home has $tiles")
    }

    // High enough for the grid to build every tile.
    @Test
    @Config(qualifiers = "en-h1600dp")
    fun theWidgetsButtons_matchHome() = assertTheWidgetMatchesHome()

    @Test
    @Config(qualifiers = "hi-h1600dp")
    fun theWidgetsButtons_matchHome_inHindi() = assertTheWidgetMatchesHome()

    @Test
    @Config(qualifiers = "te-h1600dp")
    fun theWidgetsButtons_matchHome_inTelugu() = assertTheWidgetMatchesHome()

    @Test
    fun aShortcut_opensItsSection_andBackLeadsHome() = runComposeUiTest {
        val shortcuts = GlobalContext.get().get<IncomingShortcuts>()
        shortcuts.offer(Shortcut.SILENCE)
        setContent { App() }
        waitUntil(timeoutMillis = 5_000) { exists(SilenceTags.START) }
        assertNull(shortcuts.pending.value)

        runOnIdle { shortcuts.offer(Shortcut.JAPA) }
        waitUntil(timeoutMillis = 5_000) { exists(TestTags.NEW_COUNT) }
        onNodeWithTag(TestTags.BACK).performClick()
        waitUntil(timeoutMillis = 5_000) { exists(HomeTags.GRID) }
        onNodeWithTag(SilenceTags.START).assertDoesNotExist()

        runOnIdle { shortcuts.offer(Shortcut.SANKALPA) }
        waitUntil(timeoutMillis = 5_000) { exists(SankalpaTags.LIST) }
        runOnIdle { shortcuts.offer(Shortcut.LOTUS) }
        waitUntil(timeoutMillis = 5_000) { exists(LotusTags.POND) }
    }

    /** The widget leaves out a section only when one of Home's shortcuts opens exactly the same page. */
    @Test
    fun aSectionsHomeShortcut_isTheOneThatOpensTheSamePage() = runComposeUiTest {
        val koin = GlobalContext.get()
        val offered = runBlocking {
            // Without a last count, its shortcut opens the list as well.
            val counts = koin.get<CountsRepository>()
            counts.adjust((counts.create("Gayatri", goal = null) as Outcome.Success).value, 1)
            val vow = Vow(0, "Diwali", "", listOf("Lamp"), 21, koin.get<TodayProvider>().today(), false)
            koin.get<VowsRepository>().create(vow)
            koin.getAll<ShortcutSource>().flatMap { it.observe().first() }
        }
        assertTrue(offered.any { it.id.startsWith("sankalpa:") })
        val shortcuts = koin.get<IncomingShortcuts>()
        lateinit var navController: NavHostController
        setContent {
            navController = rememberNavController()
            AppNavHost(navController)
        }
        Shortcut.entries.forEach { section ->
            runOnIdle { shortcuts.offer(section) }
            waitUntil(timeoutMillis = 5_000) { shortcuts.pending.value == null }
            val samePage = runOnIdle {
                val page = navController.currentBackStackEntry
                // An entry is found only by a route with the same arguments.
                offered.filter { runCatching { navController.getBackStackEntry(it.route) }.getOrNull() == page }
            }
            assertEquals(listOf(section.homeShortcutId), samePage.map { it.id }, "$section")
            assertSame(offered.single { it.id == section.homeShortcutId }.icon, section.icon, "$section")
        }
    }

    @Test
    fun aHomeShortcutOnTheWidget_opensItsOwnPage_andBackLeadsHome() = runComposeUiTest {
        val count = runBlocking {
            (GlobalContext.get().get<CountsRepository>().create("Gayatri", goal = null) as Outcome.Success).value
        }
        val shortcuts = GlobalContext.get().get<IncomingShortcuts>()
        shortcuts.offer(HomeShortcut("count:$count"))
        setContent { App() }
        waitUntil(timeoutMillis = 5_000) { exists(TestTags.BIG_BUTTON) }
        onNodeWithText("Gayatri", substring = true).assertExists()
        waitUntil(timeoutMillis = 5_000) { shortcuts.pending.value == null }
        onNodeWithTag(TestTags.BACK).performClick()
        waitUntil(timeoutMillis = 5_000) { exists(HomeTags.GRID) }
    }

    @Test
    fun aColourInTheSummaryFromAShortcut_opensThePond_andBackLeadsHome() = runComposeUiTest {
        GlobalContext.get().get<IncomingShortcuts>().offer(HomeShortcut("lotus.summary"))
        setContent { App() }
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Yellow")).fetchSemanticsNodes().isNotEmpty() }

        onNodeWithText("Yellow").performScrollTo().performClick()

        waitUntil(timeoutMillis = 5_000) { exists(LotusTags.POND) }
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("All flowers")).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithContentDescription("Back").performClick()
        waitUntil(timeoutMillis = 5_000) { exists(HomeTags.GRID) }
    }

    @Test
    fun aHomeShortcutThatIsGone_opensNoPage() = runComposeUiTest {
        val shortcuts = GlobalContext.get().get<IncomingShortcuts>()
        shortcuts.offer(HomeShortcut("count:99"))
        setContent { App() }
        waitUntil(timeoutMillis = 5_000) { shortcuts.pending.value == null }
        waitForIdle()
        onNodeWithTag(HomeTags.GRID).assertExists()
    }

    @Test
    fun anotherRhythmFromTheWidget_opensAboveAPausedSession() = runComposeUiTest {
        val shortcuts = GlobalContext.get().get<IncomingShortcuts>()
        fun open(id: String) = runOnIdle { shortcuts.offer(HomeShortcut(id)) }
        fun isPaused() = onAllNodes(hasText("Paused")).fetchSemanticsNodes().isNotEmpty()
        shortcuts.offer(HomeShortcut("breathe:OM"))
        setContent { App() }
        waitUntil(timeoutMillis = 5_000) { exists(BreathTags.OM_SECONDS_PREFIX + 14) }
        onNodeWithTag(BreathTags.START).performClick()
        onNodeWithTag(BreathTags.PAUSE).performClick()

        open("breathe:OM")
        waitForIdle()
        onNodeWithText("Paused").assertExists()
        open("silence")
        waitUntil(timeoutMillis = 5_000) { exists(SilenceTags.START) }
        open("breathe:OM")
        waitUntil(timeoutMillis = 5_000) { isPaused() }
        open("breathe:BOX")
        waitUntil(timeoutMillis = 5_000) { !isPaused() && exists(BreathTags.START) }
        onNodeWithContentDescription("Back").performClick()
        waitUntil(timeoutMillis = 5_000) { isPaused() }
    }

    @Test
    fun breatheWithoutARhythmFromTheWidget_goesBackToAPausedSession() = runComposeUiTest {
        val shortcuts = GlobalContext.get().get<IncomingShortcuts>()
        fun open(id: String) = runOnIdle { shortcuts.offer(HomeShortcut(id)) }
        shortcuts.offer(HomeShortcut("breathe:OM"))
        setContent { App() }
        waitUntil(timeoutMillis = 5_000) { exists(BreathTags.OM_SECONDS_PREFIX + 14) }
        onNodeWithTag(BreathTags.START).performClick()
        onNodeWithTag(BreathTags.PAUSE).performClick()

        open("breathe")
        waitUntil(timeoutMillis = 5_000) { shortcuts.pending.value == null }
        waitForIdle()
        onNodeWithText("Paused").assertExists()
        open("silence")
        waitUntil(timeoutMillis = 5_000) { exists(SilenceTags.START) }
        open("breathe")
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Paused")).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun aShortcut_neverEndsABreathingSession() = runComposeUiTest {
        val shortcuts = GlobalContext.get().get<IncomingShortcuts>()
        setContent { App() }
        openTile("breath")
        onNodeWithTag(BreathTags.START).performClick()
        onNodeWithTag(BreathTags.PAUSE).performClick()
        fun open(shortcut: Shortcut) = runOnIdle { shortcuts.offer(shortcut) }

        open(Shortcut.BREATHE)
        waitForIdle()
        onNodeWithText("Paused").assertExists()
        open(Shortcut.JAPA)
        waitUntil(timeoutMillis = 5_000) { exists(TestTags.NEW_COUNT) }
        open(Shortcut.SILENCE)
        waitUntil(timeoutMillis = 5_000) { exists(SilenceTags.START) }
        open(Shortcut.BREATHE)
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Paused")).fetchSemanticsNodes().isNotEmpty() }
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
    fun aHiddenSilence_isNotRedrawnButStillRings() = runComposeUiTest {
        var now = Instant.parse("2026-12-22T06:00:00Z")
        val alarm = StubSilenceAlarm()
        loadKoinModules(
            module {
                single<Clock> {
                    object : Clock {
                        override fun now() = now
                    }
                }
                single<SilenceAlarm> { alarm }
            },
        )
        val phone = setAppContent()
        openTile("silence")
        waitUntil(timeoutMillis = 5_000) { exists(SilenceTags.START) }
        onNodeWithTag(SilenceTags.START).performClick()
        waitUntil(timeoutMillis = 5_000) { exists(SilenceTags.TIME_LEFT) }

        runOnIdle { phone.moveTo(Lifecycle.State.CREATED) }
        now += 10.minutes
        waitUntil(timeoutMillis = 5_000) { alarm.rings == 1 }
        onNodeWithTag(SilenceTags.TIME_LEFT).assertTextEquals("10:00")

        runOnIdle { phone.moveTo(Lifecycle.State.RESUMED) }
        waitUntil(timeoutMillis = 5_000) { exists(SilenceTags.CLOSE) }
    }

    @Test
    fun aBreathingSession_isPausedWhenTheAppIsLeft() = runComposeUiTest {
        val phone = setAppContent()
        openTile("breath")
        onNodeWithTag(BreathTags.START).performClick()
        onNodeWithTag(BreathTags.PAUSE).assertExists()
        runOnIdle { phone.moveTo(Lifecycle.State.CREATED) }
        runOnIdle { phone.moveTo(Lifecycle.State.RESUMED) }
        onNodeWithText("Paused").assertExists()
        onNodeWithText("Resume").performClick()
        onNodeWithText("Paused").assertDoesNotExist()
    }

    @Test
    fun eyesClosedCounting_endsWhenThePhoneIsLocked() = runComposeUiTest {
        val phone = setAppContent()
        openJapa()
        onNodeWithTag(TestTags.NEW_COUNT).performClick()
        onNodeWithText("New count").performClick()
        waitUntil(timeoutMillis = 5_000) { exists(TestTags.EYES_CLOSED_OPEN) }
        onNodeWithTag(TestTags.EYES_CLOSED_OPEN).performClick()
        onNodeWithTag(TestTags.EYES_CLOSED).performClick()
        waitUntil(timeoutMillis = 5_000) {
            onAllNodes(hasContentDescription("1 done", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }

        runOnIdle { phone.moveTo(Lifecycle.State.CREATED) }
        runOnIdle { phone.moveTo(Lifecycle.State.RESUMED) }
        waitUntil(timeoutMillis = 5_000) { exists(TestTags.BIG_BUTTON) }
        onNodeWithTag(TestTags.EYES_CLOSED).assertDoesNotExist()
        onNodeWithTag(TestTags.COUNT).assertTextEquals("1")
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

        onNodeWithTag(MoreTags.LIST).performScrollToNode(hasTestTag(MoreTags.SETTINGS))
        onNodeWithTag(MoreTags.SETTINGS).performClick()
        waitUntil(timeoutMillis = 5_000) { exists(TestTags.SOUND_SWITCH) }
        onNodeWithContentDescription("Back").performClick()

        onNodeWithTag(MoreTags.LIST).performScrollToNode(hasTestTag(MoreTags.REMINDER))
        onNodeWithTag(MoreTags.REMINDER).performClick()
        waitUntil(timeoutMillis = 5_000) {
            onAllNodes(hasTestTag(ReminderTags.ADD)).fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithContentDescription("Back").performClick()

        onNodeWithTag(MoreTags.BACKUP).performClick()
        onNodeWithTag(BackupTags.SAVE).assertExists()
        onNodeWithContentDescription("Back").performClick()

        onNodeWithTag(MoreTags.LIST).performScrollToNode(hasTestTag(MoreTags.CLEANUP))
        onNodeWithTag(MoreTags.CLEANUP).performClick()
        onNodeWithTag(CleanupTags.BACK_UP).performClick()
        onNodeWithTag(BackupTags.SAVE).assertExists()
        onNodeWithContentDescription("Back").performClick()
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
    fun aGroupLink_opensTheListAndAsksOnce_whetherTheAppWasClosedOrOpen() = runComposeUiTest {
        val links = GlobalContext.get().get<IncomingGroupLinks>()
        fun waitFor(text: String) =
            waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
        links.offer("prana://group?n=Navaratri&t=1000")
        setContent { App() }
        waitFor("Add group “Navaratri”?")
        onNodeWithText("Add").performClick()
        waitUntil(timeoutMillis = 5_000) { exists(TestTags.ACTIVE_TOGGLE) }
        assertNull(links.pending.value)
        onNodeWithTag(TestTags.BACK).performClick()
        onNodeWithTag(HomeTags.GRID).assertExists()

        runOnIdle { links.offer("prana://group?n=Ekadashi&t=108") }
        waitFor("Add group “Ekadashi”?")
        onNodeWithText("Cancel").performClick()
        onNodeWithTag(TestTags.LIST).assertExists()
        onNodeWithText("Ekadashi").assertDoesNotExist()
    }

    @Test
    fun daysLeft_isRightAgainWhenTheUserReturnsAnotherDay() = runComposeUiTest {
        var now = Instant.parse("2026-12-22T12:00:00Z")
        loadKoinModules(
            module {
                single<Clock> {
                    object : Clock {
                        override fun now() = now
                    }
                }
            },
        )
        GlobalContext.get().get<IncomingGroupLinks>().offer("prana://group?n=Navaratri&t=1000&d=2026-12-31")
        fun waitFor(text: String) = waitUntil(timeoutMillis = 5_000) {
            onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        val phone = setAppContent()
        waitFor("Add group")
        onNodeWithText("Add").performClick()
        waitFor("9 days left")
        onNodeWithText("Navaratri").performClick()
        onNodeWithTag(TestTags.GROUP_NEW_COUNT).assertExists()

        runOnIdle { phone.moveTo(Lifecycle.State.CREATED) }
        now += 2.days
        runOnIdle { phone.moveTo(Lifecycle.State.RESUMED) }
        waitFor("7 days left")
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
        waitUntil(timeoutMillis = 5_000) {
            onAllNodes(hasTestTag(TestTags.INSIGHTS)).fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithContentDescription("Back").performClick()
        onNodeWithTag(TestTags.LIST).assertExists()
    }

    @Test
    fun groupInsights_openFromTheMenuAndReturnToTheList() = runComposeUiTest {
        createGroupWithAFinishedCount()
        setContent { App() }
        openJapa()
        waitUntil(timeoutMillis = 5_000) { exists(TestTags.GROUP_MENU) }
        onNodeWithTag(TestTags.GROUP_MENU).performClick()
        onNodeWithText("Insights").performClick()
        waitUntil(timeoutMillis = 5_000) { exists(TestTags.INSIGHTS) }
        onNodeWithContentDescription("Back").performClick()
        onNodeWithTag(TestTags.LIST).assertExists()
    }

    @Test
    fun aGroupsCompletedCounts_areListedOnItsPageAndCanBeFolded() = runComposeUiTest {
        createGroupWithAFinishedCount()
        setContent { App() }
        openJapa()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Family")).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("Family").performClick()
        waitUntil(timeoutMillis = 5_000) { exists(TestTags.GROUP_NEW_COUNT) }
        fun isShown() = onAllNodes(hasText("Gayatri")).fetchSemanticsNodes().isNotEmpty()
        val wasShown = isShown()
        onNodeWithText("Completed", substring = true).performClick()
        waitUntil(timeoutMillis = 5_000) { isShown() != wasShown }
    }

    private fun createGroupWithAFinishedCount() = runBlocking {
        val koin = GlobalContext.get()
        val counts = koin.get<CountsRepository>()
        val count = (counts.create("Gayatri", goal = 108) as Outcome.Success).value
        counts.adjust(count, 108)
        koin.get<GroupsRepository>().create(GroupInput("Family", null, 1_080, null, setOf(count)))
    }
}

/** Reminders are allowed, and none is shown. */
private class StubReminderController : ReminderController {
    override suspend fun isAllowed() = true
    override fun isExact() = true
    override fun openExactSettings() = Unit
    override val skipsKeptDays = true
    override val limitsRepeats = false
}

/** The app's lifecycle, moved by the test: CREATED is an app in the background. */
private class TestLifecycle : LifecycleOwner {
    override val lifecycle = LifecycleRegistry(this).apply { currentState = Lifecycle.State.RESUMED }

    fun moveTo(state: Lifecycle.State) {
        lifecycle.currentState = state
    }
}

/** Counts the bells it is asked to ring. */
private class StubSilenceAlarm : SilenceAlarm {
    var rings = 0
        private set

    override suspend fun isAllowed() = true
    override fun isExact() = true
    override fun openExactSettings() = Unit
    override suspend fun schedule(at: Instant) = Unit
    override suspend fun ring() {
        rings++
    }

    override suspend fun stop() = Unit
}
