package com.shivavashi.prana.feature.counter.di

import com.shivavashi.prana.feature.counter.CounterViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val counterModule = module {
    viewModelOf(::CounterViewModel)
}
