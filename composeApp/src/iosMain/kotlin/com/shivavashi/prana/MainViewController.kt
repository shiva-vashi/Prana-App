package com.shivavashi.prana

import androidx.compose.ui.window.ComposeUIViewController
import com.shivavashi.prana.di.appModules
import com.shivavashi.prana.feature.counter.groups.IncomingGroupLinks
import com.shivavashi.prana.feature.counter.reminder.IosReminderController
import com.shivavashi.prana.feature.counter.reminder.iosReminderModule
import com.shivavashi.prana.feature.silence.iosSilenceModule
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import org.koin.core.context.startKoin
import platform.UIKit.UIViewController

private var koinStarted = false

/** The iOS host for the shared [App]; Swift shows it in the app's only window. */
@Suppress("FunctionName", "ktlint:standard:function-naming")
fun MainViewController(): UIViewController {
    // SwiftUI may build the view controller more than once; Koin must start only once.
    if (!koinStarted) {
        val koin = startKoin { modules(appModules + iosReminderModule + iosSilenceModule) }.koin
        MainScope().launch { koin.get<IosReminderController>().keepInStep() }
        koinStarted = true
    }
    return ComposeUIViewController { App() }
}

/** Called from Swift's onOpenURL. Mirrors the Android intent filter (prana://group?...). */
fun openGroupLink(url: String) {
    if (url.startsWith("prana://group")) IncomingGroupLinks.offer(url)
}
