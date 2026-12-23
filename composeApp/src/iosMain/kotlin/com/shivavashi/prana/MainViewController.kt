package com.shivavashi.prana

import androidx.compose.ui.window.ComposeUIViewController
import com.shivavashi.prana.common.logging.AppLogger
import com.shivavashi.prana.di.appModules
import com.shivavashi.prana.feature.counter.groups.IncomingGroupLinks
import com.shivavashi.prana.feature.crash.CrashReports
import com.shivavashi.prana.feature.crash.recordCrashes
import com.shivavashi.prana.feature.reminder.IosReminderController
import com.shivavashi.prana.feature.reminder.iosReminderModule
import com.shivavashi.prana.feature.silence.iosSilenceModule
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import org.koin.core.Koin
import org.koin.core.context.startKoin
import platform.UIKit.UIViewController

private var startedKoin: Koin? = null

/**
 * The app's Koin graph, started by the first call only: SwiftUI may build the view controller more than
 * once, and a link can be opened before it is built.
 */
private fun koin(): Koin = startedKoin
    ?: startKoin { modules(appModules + iosReminderModule + iosSilenceModule) }.koin.also { koin ->
        startedKoin = koin
        koin.get<CrashReports>().recordCrashes()
        val logger = koin.get<AppLogger>()
        // An exception that nothing handles closes the app.
        val logFailure = CoroutineExceptionHandler { _, error ->
            logger.error("Reminders", "Keeping the reminders in step failed", error)
        }
        MainScope().launch(logFailure) { koin.get<IosReminderController>().keepInStep() }
    }

/** The iOS host for the shared [App]; Swift shows it in the app's only window. */
@Suppress("FunctionName", "ktlint:standard:function-naming")
fun MainViewController(): UIViewController {
    koin()
    return ComposeUIViewController { App() }
}

/** Called from Swift's onOpenURL. Mirrors the Android intent filter (prana://group?...). */
fun openGroupLink(url: String) {
    if (url.startsWith("prana://group")) koin().get<IncomingGroupLinks>().offer(url)
}
