package com.shivavashi.prana.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.shivavashi.prana.R
import com.shivavashi.prana.common.dispatcher.DefaultDispatcherProvider
import com.shivavashi.prana.feature.widget.GitaWidgetSettings
import com.shivavashi.prana.feature.widget.RefreshInterval
import com.shivavashi.prana.feature.widget.WidgetTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The Gita widget's Android side: verse storage, settings, rendering and the app's controller. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class GitaWidgetTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val sloka = Sloka(2, 47, "You have a right to your actions.", "On duty.", "karmaṇi — in action")

    @Before
    fun clearPrefs() {
        context.getSharedPreferences(GitaWidgetPrefs.NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    // --- SlokaRepository ---

    /** The verse stored as showing, so a test doesn't depend on which one is picked. */
    private fun showing(key: String): Sloka {
        context.getSharedPreferences(GitaWidgetPrefs.NAME, Context.MODE_PRIVATE).edit()
            .putString("last_key", key).commit()
        return assertNotNull(SlokaRepository(context).currentSloka())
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
        val repository = SlokaRepository(context)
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
        val repository = SlokaRepository(context)
        val first = assertNotNull(repository.nextSloka(nowMillis = 1_000L))
        val second = assertNotNull(repository.nextSloka(nowMillis = 2_000L))
        assertNotEquals(first.reference, second.reference)
        assertEquals(2_000L, repository.lastChangedMillis())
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

    // --- GitaWidgetProvider.renderAll ---

    private fun placeWidget() {
        shadowOf(AppWidgetManager.getInstance(context))
            .bindAppWidgetId(1, ComponentName(context, GitaWidgetProvider::class.java))
    }

    @Test
    fun renderAll_noWidgetPlaced_doesNothing() {
        GitaWidgetProvider.renderAll(context, GitaWidgetProvider.Advance.ALWAYS)
        assertNull(SlokaRepository(context).lastChangedMillis())
    }

    @Test
    fun renderAll_justChanged_keepsVerseForNeverAndIfDue() {
        placeWidget()
        val repository = SlokaRepository(context)
        val shown = repository.nextSloka(nowMillis = System.currentTimeMillis())

        GitaWidgetProvider.renderAll(context, GitaWidgetProvider.Advance.NEVER)
        GitaWidgetProvider.renderAll(context, GitaWidgetProvider.Advance.IF_DUE)

        assertEquals(shown, repository.currentSloka())
    }

    @Test
    fun renderAll_always_movesOn() {
        placeWidget()
        val repository = SlokaRepository(context)
        val shown = repository.nextSloka(nowMillis = System.currentTimeMillis())

        GitaWidgetProvider.renderAll(context, GitaWidgetProvider.Advance.ALWAYS)

        assertNotEquals(shown, repository.currentSloka())
    }

    @Test
    fun renderAll_ifDueLongAgo_movesOn() {
        placeWidget()
        val repository = SlokaRepository(context)
        val shown = repository.nextSloka(nowMillis = 0L)

        GitaWidgetProvider.renderAll(context, GitaWidgetProvider.Advance.IF_DUE)

        assertNotEquals(shown, repository.currentSloka())
    }

    // --- AndroidGitaWidgetController ---

    @Test
    fun controller_updateSettings_publishesAndSaves() = runBlocking {
        placeWidget()
        val controller = AndroidGitaWidgetController(context, DefaultDispatcherProvider())
        val dark = GitaWidgetSettings(theme = WidgetTheme.DARK, interval = RefreshInterval.DAILY)

        controller.updateSettings { dark }

        assertEquals(dark, controller.settings.value)
        assertEquals(dark, GitaWidgetPrefs(context).load())
    }

    @Test
    fun controller_quickChanges_areAllSavedInOrder() = runBlocking {
        val controller = AndroidGitaWidgetController(context, DefaultDispatcherProvider())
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
        val controller = AndroidGitaWidgetController(context, DefaultDispatcherProvider())
        val current = assertNotNull(controller.currentVerse())

        val next = assertNotNull(controller.nextVerse())

        assertNotEquals(current.reference, next.reference)
        assertEquals(next, controller.currentVerse())
    }

    @Test
    fun controller_launcherWithoutPinning_cannotAdd() {
        shadowOf(AppWidgetManager.getInstance(context)).setRequestPinAppWidgetSupported(false)
        val controller = AndroidGitaWidgetController(context, DefaultDispatcherProvider())

        val added = controller.requestAddToHomeScreen()

        assertFalse(controller.canAddToHomeScreen())
        assertFalse(added)
    }

    @Test
    fun controller_launcherWithPinning_asksToAdd() {
        shadowOf(AppWidgetManager.getInstance(context)).setRequestPinAppWidgetSupported(true)
        val controller = AndroidGitaWidgetController(context, DefaultDispatcherProvider())

        val added = controller.requestAddToHomeScreen()

        assertTrue(controller.canAddToHomeScreen())
        assertTrue(added)
    }

    @Test
    fun controller_widgetAlreadyPlaced_doesNotPinAnother() {
        val shadow = shadowOf(AppWidgetManager.getInstance(context))
        shadow.setRequestPinAppWidgetSupported(true)
        val controller = AndroidGitaWidgetController(context, DefaultDispatcherProvider())
        assertFalse(controller.isOnHomeScreen())

        placeWidget()

        assertTrue(controller.isOnHomeScreen())
        assertTrue(controller.requestAddToHomeScreen())
        assertEquals(1, GitaWidgetProvider.widgetIds(context).size)
    }
}
