package com.shivavashi.prana.feature.lotus.di

import com.shivavashi.prana.feature.lotus.LotusViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val lotusModule = module {
    viewModelOf(::LotusViewModel)
}
