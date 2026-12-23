package com.shivavashi.prana.di

import androidx.lifecycle.SavedStateHandle
import com.shivavashi.prana.feature.reminder.ReminderController
import com.shivavashi.prana.feature.silence.SilenceAlarm
import com.shivavashi.prana.feature.widget.GitaWidgetController
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.verify
import kotlin.test.Test

/**
 * Fails the build (not the user's device) if any Koin binding can't be
 * resolved. Modules are merged
 * into one graph first, since verify() checks a single module in isolation.
 * [GitaWidgetController], [ReminderController] and [SilenceAlarm] are bound by the platform, not
 * by these shared modules, and a [SavedStateHandle] comes with each ViewModel, so they are listed as
 * supplied from outside.
 */
class AppModulesTest {
    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun koinGraphResolves() {
        val graph = module { includes(appModules) }
        graph.verify(
            extraTypes = listOf(
                Long::class,
                SavedStateHandle::class,
                GitaWidgetController::class,
                ReminderController::class,
                SilenceAlarm::class,
            ),
        )
    }
}
