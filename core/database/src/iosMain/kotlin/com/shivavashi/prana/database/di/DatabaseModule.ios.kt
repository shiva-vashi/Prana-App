package com.shivavashi.prana.database.di

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.shivavashi.prana.database.PranaDatabase
import org.koin.core.module.Module
import org.koin.dsl.module

actual val driverModule: Module = module {
    single<SqlDriver> { NativeSqliteDriver(schema = PranaDatabase.Schema, name = "prana.db") }
}
