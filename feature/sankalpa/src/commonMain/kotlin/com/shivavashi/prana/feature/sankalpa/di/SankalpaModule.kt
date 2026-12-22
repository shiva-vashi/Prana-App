package com.shivavashi.prana.feature.sankalpa.di

import com.shivavashi.prana.feature.sankalpa.NewVowViewModel
import com.shivavashi.prana.feature.sankalpa.SankalpaViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val sankalpaModule = module {
    viewModelOf(::SankalpaViewModel)
    viewModelOf(::NewVowViewModel)
}
