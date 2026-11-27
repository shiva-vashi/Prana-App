package com.shivavashi.prana.data.di

import com.shivavashi.prana.data.repository.CountsRepositoryImpl
import com.shivavashi.prana.domain.repository.CountsRepository
import org.koin.dsl.module

val dataModule = module {
    single<CountsRepository> { CountsRepositoryImpl(get(), get()) }
}
