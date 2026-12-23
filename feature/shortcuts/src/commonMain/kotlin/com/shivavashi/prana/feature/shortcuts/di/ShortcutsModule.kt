package com.shivavashi.prana.feature.shortcuts.di

import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.feature.shortcuts.ChosenShortcuts
import com.shivavashi.prana.feature.shortcuts.ShortcutsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val shortcutsModule = module {
    // Every source that a feature has bound, so a new one needs nothing here.
    viewModel { ShortcutsViewModel(getAll<ShortcutSource>(), get(), get(), get()) }
    single { ChosenShortcuts(getAll<ShortcutSource>(), get()) }
}
