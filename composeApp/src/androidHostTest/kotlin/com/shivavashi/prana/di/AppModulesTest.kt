package com.shivavashi.prana.di

import androidx.lifecycle.SavedStateHandle
import com.shivavashi.prana.feature.reminder.ReminderController
import com.shivavashi.prana.feature.silence.SilenceAlarm
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.verify
import kotlin.test.Test

/**
 * Fails the build (not the user's device) if any Koin binding can't be
 * resolved. Modules are merged
 * into one graph first, since verify() checks a single module in isolation.
 * [ReminderController] and [SilenceAlarm] are bound by the platform, not
 * by these shared modules, and a [SavedStateHandle] comes with each ViewModel, so they are listed as
 * supplied from outside. So is the list of shortcut sources, which Koin gathers with `getAll`.
 */
class AppModulesTest {
    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun koinGraphResolves() {
        val graph = module { includes(appModules) }
        graph.verify(
            extraTypes = listOf(
                Long::class,
                List::class,
                SavedStateHandle::class,
                ReminderController::class,
                SilenceAlarm::class,
            ),
        )
    }
}
