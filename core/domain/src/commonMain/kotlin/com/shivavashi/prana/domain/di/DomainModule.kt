package com.shivavashi.prana.domain.di

import com.shivavashi.prana.domain.usecase.AdjustCountUseCase
import com.shivavashi.prana.domain.usecase.CreateCountUseCase
import com.shivavashi.prana.domain.usecase.DeleteCountUseCase
import com.shivavashi.prana.domain.usecase.ObserveCountUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.ObserveSortedCountsUseCase
import com.shivavashi.prana.domain.usecase.RenameCountUseCase
import com.shivavashi.prana.domain.usecase.ResetCountUseCase
import com.shivavashi.prana.domain.usecase.RestoreCountUseCase
import com.shivavashi.prana.domain.usecase.SetDoneUseCase
import com.shivavashi.prana.domain.usecase.UpdateCountSettingsUseCase
import com.shivavashi.prana.domain.usecase.UpdateCounterSettingsUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val domainModule = module {
    factoryOf(::ObserveSortedCountsUseCase)
    factoryOf(::ObserveCountUseCase)
    factoryOf(::ObserveCounterSettingsUseCase)
    factoryOf(::CreateCountUseCase)
    factoryOf(::RenameCountUseCase)
    factoryOf(::AdjustCountUseCase)
    factoryOf(::SetDoneUseCase)
    factoryOf(::ResetCountUseCase)
    factoryOf(::UpdateCountSettingsUseCase)
    factoryOf(::DeleteCountUseCase)
    factoryOf(::RestoreCountUseCase)
    factoryOf(::UpdateCounterSettingsUseCase)
}
