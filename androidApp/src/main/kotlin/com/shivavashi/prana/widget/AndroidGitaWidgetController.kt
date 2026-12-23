package com.shivavashi.prana.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.feature.widget.GitaVerse
import com.shivavashi.prana.feature.widget.GitaWidgetController
import com.shivavashi.prana.feature.widget.GitaWidgetSettings
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Binds the Android widget controller; [com.shivavashi.prana.PranaApplication] adds it to the graph. */
val gitaWidgetModule = module {
    single<GitaWidgetController> { AndroidGitaWidgetController(androidContext(), get()) }
}

/** The app's Gita widget page, backed by [GitaWidgetPrefs], [SlokaRepository] and [GitaWidgetProvider]. */
class AndroidGitaWidgetController(context: Context, private val dispatchers: DispatcherProvider) :
    GitaWidgetController {

    private val context = context.applicationContext
    private val prefs = GitaWidgetPrefs(this.context)
    private val state = MutableStateFlow(prefs.load())

    /** One save at a time, or an older one could finish last. */
    private val saves = Mutex()

    override val settings: StateFlow<GitaWidgetSettings> = state.asStateFlow()

    override suspend fun updateSettings(change: (GitaWidgetSettings) -> GitaWidgetSettings) {
        state.update(change)
        // Not cancellable: leaving the page must not drop a change that is waiting for the one before it.
        withContext(dispatchers.io + NonCancellable) {
            saves.withLock {
                prefs.save(state.value) // the newest, which may hold later changes too
                GitaWidgetProvider.renderAll(context)
            }
        }
    }

    override suspend fun currentVerse(): GitaVerse? = withContext(dispatchers.io) {
        SlokaRepository(context).currentSloka()?.toVerse()
    }

    override suspend fun nextVerse(): GitaVerse? = withContext(dispatchers.io) {
        val sloka = SlokaRepository(context).nextSloka()
        GitaWidgetProvider.renderAll(context)
        sloka?.toVerse()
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
