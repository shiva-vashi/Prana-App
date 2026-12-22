package com.shivavashi.prana.feature.settings.di

import com.shivavashi.prana.feature.settings.SettingsViewModel
import com.shivavashi.prana.feature.settings.backup.BackupViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val settingsModule = module {
    viewModelOf(::SettingsViewModel)
    viewModelOf(::BackupViewModel)
}
