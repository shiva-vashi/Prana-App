package com.shivavashi.prana.domain.di

import com.shivavashi.prana.domain.usecase.IncrementCountUseCase
import com.shivavashi.prana.domain.usecase.ObserveHistoryUseCase
import com.shivavashi.prana.domain.usecase.ObserveTodayUseCase
import com.shivavashi.prana.domain.usecase.ResetCountUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val domainModule = module {
    factoryOf(::ObserveTodayUseCase)
    factoryOf(::ObserveHistoryUseCase)
    factoryOf(::IncrementCountUseCase)
    factoryOf(::ResetCountUseCase)
}
