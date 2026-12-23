package com.shivavashi.prana.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Resources
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.shivavashi.prana.MainActivity
import com.shivavashi.prana.R
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.logging.AppLogger
import com.shivavashi.prana.feature.widget.GitaWidgetSettings
import com.shivavashi.prana.feature.widget.RefreshInterval
import com.shivavashi.prana.feature.widget.WidgetTheme
import com.shivavashi.prana.testing.FakeClock
import com.shivavashi.prana.testing.RecordingLogger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The Gita widget's Android side: verse storage, settings, rendering and the app's controller. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class GitaWidgetTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val sloka = Sloka(2, 47, "You have a right to your actions.", "On duty.", "karmaṇi — in action")

    private val clock = FakeClock(Instant.parse("2026-12-22T06:00:00Z"))
    private val recorder = RecordingLogger()

    /** The main thread stays the test's own, so it waits for the work of a broadcast. */
    private val dispatchers = object : DispatcherProvider {
        override val main: CoroutineDispatcher = Dispatchers.Unconfined
        override val default: CoroutineDispatcher = Dispatchers.Default
        override val io: CoroutineDispatcher = Dispatchers.IO
    }

    private fun controller(context: Context = this.context) = AndroidGitaWidgetController(context, dispatchers, clock)

    @After
    fun tearDown() = stopKoin()

    @Before
    fun clearPrefs() {
        context.getSharedPreferences(GitaWidgetPrefs.NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    // --- SlokaRepository ---

    /** The verse stored as showing, so a test doesn't depend on which one is picked. */
    private fun showing(key: String): Sloka {
        context.getSharedPreferences(GitaWidgetPrefs.NAME, Context.MODE_PRIVATE).edit()
            .putString("last_key", key).commit()
        return assertNotNull(SlokaRepository(context, clock).currentSloka())
    }

    @Test
    fun repository_readsEveryFieldOfAVerse() {
        val verse = showing("2-47")
        assertEquals("2.47", verse.reference)
        assertTrue(verse.translation.isNotBlank())
        assertTrue(verse.explanation.isNotBlank())
        assertTrue(verse.wordMeanings.isNotBlank())
        assertEquals(3, setOf(verse.translation, verse.explanation, verse.wordMeanings).size)
    }

    @Test
    fun repository_verseWithoutNotes_hasThemEmpty() {
        // The bundled text has no explanation for 1.3 and neither note for 8.5.
        val noExplanation = showing("1-3")
        assertTrue(noExplanation.translation.isNotBlank())
        assertEquals("", noExplanation.explanation)
        assertTrue(noExplanation.wordMeanings.isNotBlank())
        val noNotes = showing("8-5")
        assertTrue(noNotes.translation.isNotBlank())
        assertEquals("" to "", noNotes.explanation to noNotes.wordMeanings)
    }

    @Test
    fun repository_firstCurrentPicksAVerseAndKeepsIt() {
        val repository = SlokaRepository(context, clock)
        assertNull(repository.lastChangedMillis())
        val first = assertNotNull(repository.currentSloka())
        // Every bundled verse has a translation, but not every one has notes.
        assertTrue(first.translation.isNotBlank())
        assertNotNull(repository.lastChangedMillis())
        // Asking again returns the same verse rather than a new one.
        assertEquals(first, repository.currentSloka())
    }

    @Test
    fun repository_nextNeverRepeatsAndRecordsTime() {
        val repository = SlokaRepository(context, clock)
        val first = assertNotNull(repository.nextSloka())
        clock.time += 1.minutes
        val second = assertNotNull(repository.nextSloka())
        assertNotEquals(first.reference, second.reference)
        assertEquals(clock.time.toEpochMilliseconds(), repository.lastChangedMillis())
        assertEquals(second, repository.currentSloka())
    }

    // --- GitaWidgetPrefs ---

    @Test
    fun prefs_defaultsThenRoundTrip() {
        val prefs = GitaWidgetPrefs(context)
        assertEquals(GitaWidgetSettings(), prefs.load())
        val custom = GitaWidgetSettings(
            theme = WidgetTheme.DARK,
            showReference = false,
            showTranslation = false,
            showExplanation = true,
            showWordMeanings = true,
            interval = RefreshInterval.MANUAL,
        )
        prefs.save(custom)
        assertEquals(custom, GitaWidgetPrefs(context).load())
    }

    @Test
    fun prefs_unreadableOrEmptyChoices_fallBackSafely() {
        context.getSharedPreferences(GitaWidgetPrefs.NAME, Context.MODE_PRIVATE).edit()
            .putString("theme", "PURPLE")
            .putString("interval", "WEEKLY")
            .putBoolean("show_translation", false)
            .commit()
        val loaded = GitaWidgetPrefs(context).load()
        assertEquals(WidgetTheme.SYSTEM, loaded.theme)
        assertEquals(RefreshInterval.MINUTES_30, loaded.interval)
        // A widget with no verse text is never loaded; translation comes back on.
        assertTrue(loaded.showTranslation)
    }

    // --- GitaWidgetProvider.views ---

    private fun render(settings: GitaWidgetSettings, sloka: Sloka? = this.sloka): View =
        GitaWidgetProvider.views(context, sloka, settings).apply(context, FrameLayout(context))

    private fun View.text(id: Int): TextView = findViewById(id)

    @Test
    fun views_defaultSettings_showReferenceAndTranslationOnly() {
        val view = render(GitaWidgetSettings())
        assertEquals("Bhagavad Gita 2.47", view.text(R.id.gita_reference).text.toString())
        assertEquals(sloka.translation, view.text(R.id.gita_text).text.toString())
        assertEquals(View.VISIBLE, view.text(R.id.gita_text).visibility)
        assertEquals(View.GONE, view.text(R.id.gita_explanation).visibility)
        assertEquals(View.GONE, view.text(R.id.gita_meanings).visibility)
    }

    @Test
    fun views_allNotesWithoutReference() {
        val settings = GitaWidgetSettings(
            showReference = false,
            showTranslation = false,
            showExplanation = true,
            showWordMeanings = true,
        )
        val view = render(settings)
        assertEquals("Bhagavad Gita", view.text(R.id.gita_reference).text.toString())
        assertEquals(View.GONE, view.text(R.id.gita_text).visibility)
        assertEquals(sloka.explanation, view.text(R.id.gita_explanation).text.toString())
        assertEquals(sloka.wordMeanings, view.text(R.id.gita_meanings).text.toString())
    }

    @Test
    fun views_blankNote_staysHiddenEvenWhenTurnedOn() {
        val view = render(GitaWidgetSettings(showExplanation = true), sloka.copy(explanation = " "))
        assertEquals(View.GONE, view.text(R.id.gita_explanation).visibility)
    }

    @Test
    fun views_noVerse_keepsPlaceholder() {
        val view = render(GitaWidgetSettings(), sloka = null)
        assertEquals(context.getString(R.string.gita_widget_placeholder), view.text(R.id.gita_text).text.toString())
    }

    @Test
    fun views_lightAndDarkThemes_pinTheirColours() {
        listOf(
            WidgetTheme.LIGHT to R.color.gita_widget_text_light,
            WidgetTheme.DARK to R.color.gita_widget_text_dark,
        ).forEach { (theme, textColor) ->
            val view = render(GitaWidgetSettings(theme = theme))
            val expected = ContextCompat.getColor(context, textColor)
            assertEquals(expected, view.text(R.id.gita_text).currentTextColor, "$theme")
        }
    }

    @Test
    fun views_systemTheme_keepsLayoutColours() {
        val view = render(GitaWidgetSettings(theme = WidgetTheme.SYSTEM))
        assertEquals(
            ContextCompat.getColor(context, R.color.gita_widget_text),
            view.text(R.id.gita_text).currentTextColor,
        )
    }

    // --- GitaWidgetProvider ---

    private fun placeWidget() {
        shadowOf(AppWidgetManager.getInstance(context))
            .bindAppWidgetId(1, ComponentName(context, GitaWidgetProvider::class.java))
    }

    private fun startApp(widget: AndroidGitaWidgetController = controller()) {
        startKoin {
            modules(
                module {
                    single<DispatcherProvider> { dispatchers }
                    single<AppLogger> { recorder }
                    single { widget }
                },
            )
        }
    }

    /** Sends [action] to the widget as Android does, and waits until the broadcast has finished. */
    private fun broadcast(action: String) {
        var isFinished = false
        // Android calls the last receiver of an ordered broadcast once the ones before it have finished.
        val last = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                isFinished = true
            }
        }
        val intent = Intent(context, GitaWidgetProvider::class.java).setAction(action)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(1))
        context.sendOrderedBroadcast(intent, null, last, null, 0, null, null)
        val end = System.nanoTime() + 5_000_000_000
        while (!isFinished && System.nanoTime() < end) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(5)
        }
        assertTrue(isFinished, "The broadcast never finished")
    }

    private fun shownReference(): String = shadowOf(AppWidgetManager.getInstance(context))
        .getViewFor(1).text(R.id.gita_reference).text.toString()

    @Test
    fun wakeUp_beforeTheIntervalHasPassed_keepsTheVerse() {
        placeWidget()
        startApp()
        val shown = assertNotNull(SlokaRepository(context, clock).nextSloka())
        clock.time += 10.minutes

        broadcast(AppWidgetManager.ACTION_APPWIDGET_UPDATE)

        assertEquals("Bhagavad Gita ${shown.reference}", shownReference())
    }

    @Test
    fun wakeUp_onceTheIntervalHasPassed_movesOn() {
        placeWidget()
        startApp()
        val repository = SlokaRepository(context, clock)
        val shown = assertNotNull(repository.nextSloka())
        clock.time += 30.minutes

        broadcast(AppWidgetManager.ACTION_APPWIDGET_UPDATE)

        val next = assertNotNull(repository.currentSloka())
        assertNotEquals(shown, next)
        assertEquals("Bhagavad Gita ${next.reference}", shownReference())
    }

    @Test
    fun nextButton_movesOnAtOnce() {
        placeWidget()
        startApp()
        val repository = SlokaRepository(context, clock)
        val shown = repository.nextSloka()

        broadcast(ACTION_NEXT)

        assertNotEquals(shown, repository.currentSloka())
        assertEquals(emptyList(), recorder.errors)
    }

    @Test
    fun nextButton_withoutAWidget_picksNoVerse() {
        startApp()
        broadcast(ACTION_NEXT)
        assertNull(SlokaRepository(context, clock).lastChangedMillis())
    }

    @Test
    fun aDrawThatFails_isLoggedAndFinishesTheBroadcast() {
        placeWidget()
        val broken = object : ContextWrapper(context) {
            override fun getApplicationContext(): Context = this
            override fun getResources(): Resources = error("no verses")
        }
        startApp(controller(broken))

        broadcast(ACTION_NEXT)

        assertEquals(listOf("no verses"), recorder.errors.map { it?.message })
    }

    @Test
    fun onUpdate_outsideABroadcast_stillDraws() {
        placeWidget()
        startApp()

        GitaWidgetProvider().onUpdate(context, AppWidgetManager.getInstance(context), intArrayOf(1))

        val end = System.nanoTime() + 5_000_000_000
        while (SlokaRepository(context, clock).lastChangedMillis() == null && System.nanoTime() < end) Thread.sleep(5)
        assertNotNull(SlokaRepository(context, clock).lastChangedMillis())
    }

    @Test
    fun tappingTheWidget_opensTheAppAsTheLauncherDoes() {
        render(GitaWidgetSettings()).performClick()

        val opened = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertEquals(MainActivity::class.java.name, opened.component?.className)
        // So an open app comes back on the page it was on.
        assertEquals(Intent.ACTION_MAIN, opened.action)
        assertEquals(setOf(Intent.CATEGORY_LAUNCHER), opened.categories)
    }

    /** Lets a second redraw start while the first reads the verses, unless something keeps them apart. */
    @Test
    fun redraws_fromTheWidgetAndTheApp_neverOverlap() = runBlocking {
        placeWidget()
        val readers = AtomicInteger()
        val most = AtomicInteger()
        val slow = object : ContextWrapper(context) {
            override fun getApplicationContext(): Context = this
            override fun getResources(): Resources {
                most.accumulateAndGet(readers.incrementAndGet(), ::maxOf)
                Thread.sleep(20)
                readers.decrementAndGet()
                return super.getResources()
            }
        }
        val widget = controller(slow)

        coroutineScope {
            repeat(3) {
                launch { widget.redraw(GitaWidgetProvider.Advance.ALWAYS, intArrayOf(1)) }
                launch { widget.nextVerse() }
                launch { widget.updateSettings { it.copy(showExplanation = !it.showExplanation) } }
            }
        }

        assertEquals(1, most.get())
    }

    // --- AndroidGitaWidgetController ---

    @Test
    fun controller_updateSettings_publishesAndSaves() = runBlocking {
        placeWidget()
        val controller = controller()
        val dark = GitaWidgetSettings(theme = WidgetTheme.DARK, interval = RefreshInterval.DAILY)

        controller.updateSettings { dark }

        assertEquals(dark, controller.settings.value)
        assertEquals(dark, GitaWidgetPrefs(context).load())
    }

    @Test
    fun controller_quickChanges_areAllSavedInOrder() = runBlocking {
        val controller = controller()
        // Often enough that saves on several threads would overtake each other.
        repeat(100) { round ->
            val isOn = round % 2 == 0
            coroutineScope {
                launch { controller.updateSettings { it.copy(showReference = !isOn) } }
                launch { controller.updateSettings { it.copy(theme = WidgetTheme.entries[round % 3]) } }
                launch { controller.updateSettings { it.copy(showExplanation = isOn) } }
                launch { controller.updateSettings { it.copy(showReference = isOn) } }
            }
            val expected = GitaWidgetSettings(
                theme = WidgetTheme.entries[round % 3],
                showReference = isOn,
                showExplanation = isOn,
            )
            assertEquals(expected, controller.settings.value)
            assertEquals(expected, GitaWidgetPrefs(context).load())
        }
    }

    @Test
    fun controller_nextVerse_becomesTheCurrentVerse() = runBlocking {
        placeWidget()
        val controller = controller()
        val current = assertNotNull(controller.currentVerse())

        val next = assertNotNull(controller.nextVerse())

        assertNotEquals(current.reference, next.reference)
        assertEquals(next, controller.currentVerse())
    }

    @Test
    fun controller_launcherWithoutPinning_cannotAdd() {
        shadowOf(AppWidgetManager.getInstance(context)).setRequestPinAppWidgetSupported(false)
        val controller = controller()

        val added = controller.requestAddToHomeScreen()

        assertFalse(controller.canAddToHomeScreen())
        assertFalse(added)
    }

    @Test
    fun controller_launcherWithPinning_asksToAdd() {
        shadowOf(AppWidgetManager.getInstance(context)).setRequestPinAppWidgetSupported(true)
        val controller = controller()

        val added = controller.requestAddToHomeScreen()

        assertTrue(controller.canAddToHomeScreen())
        assertTrue(added)
    }

    @Test
    fun controller_widgetAlreadyPlaced_doesNotPinAnother() {
        val shadow = shadowOf(AppWidgetManager.getInstance(context))
        shadow.setRequestPinAppWidgetSupported(true)
        val controller = controller()
        assertFalse(controller.isOnHomeScreen())

        placeWidget()

        assertTrue(controller.isOnHomeScreen())
        assertTrue(controller.requestAddToHomeScreen())
        assertEquals(1, GitaWidgetProvider.widgetIds(context).size)
    }

    private companion object {
        /** What the ↻ button sends. */
        const val ACTION_NEXT = "com.shivavashi.prana.widget.GITA_NEXT"
    }
}
