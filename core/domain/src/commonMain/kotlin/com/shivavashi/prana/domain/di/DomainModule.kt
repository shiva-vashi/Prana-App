package com.shivavashi.prana.domain.di

import com.shivavashi.prana.domain.usecase.DecrementCountUseCase
import com.shivavashi.prana.domain.usecase.IncrementCountUseCase
import com.shivavashi.prana.domain.usecase.ObserveGoalUseCase
import com.shivavashi.prana.domain.usecase.ObserveHistoryUseCase
import com.shivavashi.prana.domain.usecase.ObserveTodayUseCase
import com.shivavashi.prana.domain.usecase.ResetCountUseCase
import com.shivavashi.prana.domain.usecase.SetCountUseCase
import com.shivavashi.prana.domain.usecase.SetGoalUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val domainModule = module {
    factoryOf(::ObserveTodayUseCase)
    factoryOf(::ObserveHistoryUseCase)
    factoryOf(::ObserveGoalUseCase)
    factoryOf(::IncrementCountUseCase)
    factoryOf(::DecrementCountUseCase)
    factoryOf(::ResetCountUseCase)
    factoryOf(::SetCountUseCase)
    factoryOf(::SetGoalUseCase)
}
