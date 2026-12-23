package com.shivavashi.prana.feature.sankalpa.di

import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.feature.sankalpa.NewVowViewModel
import com.shivavashi.prana.feature.sankalpa.SankalpaShortcuts
import com.shivavashi.prana.feature.sankalpa.SankalpaViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val sankalpaModule = module {
    singleOf(::SankalpaShortcuts) bind ShortcutSource::class
    viewModelOf(::SankalpaViewModel)
    viewModelOf(::NewVowViewModel)
}
