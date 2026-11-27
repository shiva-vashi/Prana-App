package com.shivavashi.prana.database.di

import com.shivavashi.prana.database.PranaDatabase
import org.koin.core.module.Module
import org.koin.dsl.module

/** The SqlDriver is platform-specific; supplied by [driverModule]. */
expect val driverModule: Module

/** Builds the database from whichever driver the platform provides. */
val databaseModule = module {
    single { PranaDatabase(get()) }
}
