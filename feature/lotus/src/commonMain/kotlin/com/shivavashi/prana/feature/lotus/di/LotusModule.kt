package com.shivavashi.prana.feature.lotus.di

import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.feature.lotus.LotusShortcuts
import com.shivavashi.prana.feature.lotus.LotusViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val lotusModule = module {
    singleOf(::LotusShortcuts) bind ShortcutSource::class
    viewModelOf(::LotusViewModel)
}
