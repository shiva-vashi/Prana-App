package com.shivavashi.prana

import android.app.Application
import com.shivavashi.prana.di.appModules
import com.shivavashi.prana.widget.gitaWidgetModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

/** Starts the Koin DI graph once, at process start. */
class PranaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@PranaApplication)
            // The Gita widget exists only on Android, so its controller is bound here.
            modules(appModules + gitaWidgetModule)
        }
    }
}
