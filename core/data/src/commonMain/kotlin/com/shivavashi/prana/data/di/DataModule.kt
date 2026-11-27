package com.shivavashi.prana.data.di

import com.shivavashi.prana.data.repository.CountsRepositoryImpl
import com.shivavashi.prana.data.repository.GroupsRepositoryImpl
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.domain.repository.GroupsRepository
import org.koin.dsl.module

val dataModule = module {
    single<CountsRepository> { CountsRepositoryImpl(get(), get()) }
    single<GroupsRepository> { GroupsRepositoryImpl(get(), get()) }
}
