package com.shivavashi.prana.feature.reminder.di

import com.shivavashi.prana.feature.reminder.ReminderViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Each platform adds its own [com.shivavashi.prana.feature.reminder.ReminderController]. */
val reminderModule = module {
    viewModelOf(::ReminderViewModel)
}
