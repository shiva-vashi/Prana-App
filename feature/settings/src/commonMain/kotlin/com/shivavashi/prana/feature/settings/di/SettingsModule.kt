package com.shivavashi.prana.feature.settings.di

import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.feature.settings.SettingsShortcuts
import com.shivavashi.prana.feature.settings.SettingsViewModel
import com.shivavashi.prana.feature.settings.backup.BackupViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val settingsModule = module {
    singleOf(::SettingsShortcuts) bind ShortcutSource::class
    viewModelOf(::SettingsViewModel)
    viewModelOf(::BackupViewModel)
}
