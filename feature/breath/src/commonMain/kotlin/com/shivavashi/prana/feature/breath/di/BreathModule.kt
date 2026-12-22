package com.shivavashi.prana.feature.breath.di

import com.shivavashi.prana.feature.breath.BreathViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import kotlin.time.TimeSource

val breathModule = module {
    single<TimeSource> { TimeSource.Monotonic }
    viewModelOf(::BreathViewModel)
}
