package com.shivavashi.prana

import android.app.Application
import android.content.res.Configuration
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.logging.AppLogger
import com.shivavashi.prana.di.appModules
import com.shivavashi.prana.feature.crash.CrashReports
import com.shivavashi.prana.feature.crash.recordCrashes
import com.shivavashi.prana.feature.shortcuts.ChosenShortcuts
import com.shivavashi.prana.feature.widget.HomeShortcutsSource
import com.shivavashi.prana.feature.widget.ShortcutsWidget
import com.shivavashi.prana.feature.widget.followHomeShortcuts
import com.shivavashi.prana.reminder.AndroidReminderController
import com.shivavashi.prana.reminder.androidReminderModule
import com.shivavashi.prana.silence.androidSilenceModule
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.dsl.module

/** The page to choose the widget's buttons and Home's shortcuts are different features. */
private val widgetSettingsModule = module {
    single { HomeShortcutsSource(get<ChosenShortcuts>()::observe) }
}

/** Starts the Koin DI graph once, at process start, and keeps the reminders' alarms right from then on. */
class PranaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val koin = startKoin {
            androidContext(this@PranaApplication)
            // The alarms of reminders and silences are Android code, so they are bound here.
            modules(appModules + androidReminderModule + androidSilenceModule + widgetSettingsModule)
        }.koin
        koin.get<CrashReports>().recordCrashes()
        registerActivityLifecycleCallbacks(koin.get<AppOnScreen>())
        keepRemindersInStep(koin)
        keepWidgetInStep(koin)
    }

    /** The widget shows its texts in the app's language, which can change while the app runs. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        ShortcutsWidget.refresh(this)
    }

    /**
     * At every process start, because Android drops the alarms without telling the app when the user
     * force-stops it. `keepInStep` logs its own failures and goes on; anything beyond that is logged here, because
     * it must not close the app each time it opens.
     */
    private fun keepRemindersInStep(koin: Koin) {
        launchLogged(koin, "Reminders", "Keeping the alarms in step failed") {
            koin.get<AndroidReminderController>().keepInStep()
        }
    }

    /** A widget can show Home's shortcuts, which change with the user's counts, groups and sankalpas. */
    private fun keepWidgetInStep(koin: Koin) {
        launchLogged(koin, "Widget", "Keeping the widget in step failed") {
            ShortcutsWidget.followHomeShortcuts(this, koin.get<ChosenShortcuts>().observe(), koin.get())
        }
    }

    /** For as long as the process lives. */
    private fun launchLogged(koin: Koin, tag: String, failure: String, block: suspend () -> Unit) {
        val logger = koin.get<AppLogger>()
        val logFailure = CoroutineExceptionHandler { _, error -> logger.error(tag, failure, error) }
        CoroutineScope(koin.get<DispatcherProvider>().main + logFailure).launch { block() }
    }
}
