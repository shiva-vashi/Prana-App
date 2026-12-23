package com.shivavashi.prana.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.feature.widget.GitaVerse
import com.shivavashi.prana.feature.widget.GitaWidgetController
import com.shivavashi.prana.feature.widget.GitaWidgetSettings
import com.shivavashi.prana.feature.widget.RefreshPolicy
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.Clock

/** Binds the Android widget controller; [com.shivavashi.prana.PranaApplication] adds it to the graph. */
val gitaWidgetModule = module {
    single { AndroidGitaWidgetController(androidContext(), get(), get()) } bind GitaWidgetController::class
}

/**
 * The Gita widget's verse, settings and drawing, off the main thread, for the app's Gita widget page and
 * [GitaWidgetProvider].
 */
class AndroidGitaWidgetController(
    context: Context,
    private val dispatchers: DispatcherProvider,
    private val clock: Clock,
) : GitaWidgetController {

    private val context = context.applicationContext
    private val prefs = GitaWidgetPrefs(this.context)
    private val slokas = SlokaRepository(this.context, clock)
    private val state = MutableStateFlow(prefs.load())

    /** One save, new verse or redraw at a time, or an older one could finish last. */
    private val turns = Mutex()

    override val settings: StateFlow<GitaWidgetSettings> = state.asStateFlow()

    override suspend fun updateSettings(change: (GitaWidgetSettings) -> GitaWidgetSettings) {
        state.update(change)
        // Not cancellable: leaving the page must not drop a change that is waiting for the one before it.
        withContext(dispatchers.io + NonCancellable) {
            turns.withLock {
                prefs.save(state.value) // the newest, which may hold later changes too
                draw { slokas.currentSloka() }
            }
        }
    }

    override suspend fun currentVerse(): GitaVerse? = withContext(dispatchers.io) {
        turns.withLock { slokas.currentSloka() }?.toVerse()
    }

    override suspend fun nextVerse(): GitaVerse? = withContext(dispatchers.io) {
        turns.withLock {
            slokas.nextSloka().also { sloka -> draw { sloka } }
        }?.toVerse()
    }

    /** Draws the widgets with these [ids] again with the saved settings, on a new verse if [advance] says so. */
    suspend fun redraw(advance: GitaWidgetProvider.Advance, ids: IntArray) = withContext(dispatchers.io) {
        turns.withLock { draw(ids) { if (movesOn(advance)) slokas.nextSloka() else slokas.currentSloka() } }
    }

    private fun movesOn(advance: GitaWidgetProvider.Advance): Boolean = when (advance) {
        GitaWidgetProvider.Advance.ALWAYS -> true
        GitaWidgetProvider.Advance.IF_DUE ->
            RefreshPolicy.isDue(slokas.lastChangedMillis(), clock.now().toEpochMilliseconds(), prefs.load().interval)
    }

    /** Reads [sloka] only if there is a widget to show it. */
    private fun draw(ids: IntArray = GitaWidgetProvider.widgetIds(context), sloka: () -> Sloka?) {
        if (ids.isEmpty()) return
        val shown = sloka()
        val settings = prefs.load()
        val manager = AppWidgetManager.getInstance(context)
        ids.forEach { manager.updateAppWidget(it, GitaWidgetProvider.views(context, shown, settings)) }
    }

    override fun canAddToHomeScreen(): Boolean = AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported

    override fun isOnHomeScreen(): Boolean = GitaWidgetProvider.widgetIds(context).isNotEmpty()

    /** Never pins a second widget: returns true without asking when one is already placed. */
    override fun requestAddToHomeScreen(): Boolean {
        if (isOnHomeScreen()) return true
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, GitaWidgetProvider::class.java)
        return manager.isRequestPinAppWidgetSupported && manager.requestPinAppWidget(provider, null, null)
    }

    private fun Sloka.toVerse() = GitaVerse(chapter, verse, translation, explanation, wordMeanings)
}
