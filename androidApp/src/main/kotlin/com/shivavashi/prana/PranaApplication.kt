package com.shivavashi.prana

import android.app.Application
import com.shivavashi.prana.di.appModules
import com.shivavashi.prana.reminder.reminderModule
import com.shivavashi.prana.silence.androidSilenceModule
import com.shivavashi.prana.widget.gitaWidgetModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

/** Starts the Koin DI graph once, at process start. */
class PranaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@PranaApplication)
            // The Gita widget and the alarms of reminders and silences are Android code, so they are bound here.
            modules(appModules + gitaWidgetModule + reminderModule + androidSilenceModule)
        }
    }
}
