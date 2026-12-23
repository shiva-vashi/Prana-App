package com.shivavashi.prana.feature.reminder.di

import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.feature.reminder.ReminderShortcuts
import com.shivavashi.prana.feature.reminder.ReminderViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

/** Each platform adds its own [com.shivavashi.prana.feature.reminder.ReminderController]. */
val reminderModule = module {
    singleOf(::ReminderShortcuts) bind ShortcutSource::class
    viewModelOf(::ReminderViewModel)
}
