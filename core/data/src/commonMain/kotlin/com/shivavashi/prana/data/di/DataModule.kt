package com.shivavashi.prana.data.di

import com.shivavashi.prana.data.repository.CounterRepositoryImpl
import com.shivavashi.prana.domain.repository.CounterRepository
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val dataModule = module {
    singleOf(::CounterRepositoryImpl) bind CounterRepository::class
}
