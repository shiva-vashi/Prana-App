package com.shivavashi.prana

import android.app.Application
import android.content.res.Configuration
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.logging.AppLogger
import com.shivavashi.prana.di.appModules
import com.shivavashi.prana.feature.crash.CrashReports
import com.shivavashi.prana.feature.crash.recordCrashes
import com.shivavashi.prana.feature.widget.ShortcutsWidget
import com.shivavashi.prana.reminder.AndroidReminderController
import com.shivavashi.prana.reminder.androidReminderModule
import com.shivavashi.prana.silence.androidSilenceModule
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.core.context.startKoin

/** Starts the Koin DI graph once, at process start, and keeps the reminders' alarms right from then on. */
class PranaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val koin = startKoin {
            androidContext(this@PranaApplication)
            // The alarms of reminders and silences are Android code, so they are bound here.
            modules(appModules + androidReminderModule + androidSilenceModule)
        }.koin
        koin.get<CrashReports>().recordCrashes()
        registerActivityLifecycleCallbacks(koin.get<AppOnScreen>())
        keepRemindersInStep(koin)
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
        val logger = koin.get<AppLogger>()
        val logFailure = CoroutineExceptionHandler { _, error ->
            logger.error("Reminders", "Keeping the alarms in step failed", error)
        }
        CoroutineScope(koin.get<DispatcherProvider>().main + logFailure).launch {
            koin.get<AndroidReminderController>().keepInStep()
        }
    }
}
