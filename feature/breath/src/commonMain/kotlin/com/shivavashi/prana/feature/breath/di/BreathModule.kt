package com.shivavashi.prana.feature.breath.di

import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.feature.breath.BreathShortcuts
import com.shivavashi.prana.feature.breath.BreathViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.TimeSource

val breathModule = module {
    singleOf(::BreathShortcuts) bind ShortcutSource::class
    single<TimeSource> { TimeSource.Monotonic }
    viewModelOf(::BreathViewModel)
}
