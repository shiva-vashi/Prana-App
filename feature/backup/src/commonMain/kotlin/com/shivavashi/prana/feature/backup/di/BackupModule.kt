package com.shivavashi.prana.feature.backup.di

import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.feature.backup.BackupShortcuts
import com.shivavashi.prana.feature.backup.BackupViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val backupModule = module {
    singleOf(::BackupShortcuts) bind ShortcutSource::class
    viewModelOf(::BackupViewModel)
}
