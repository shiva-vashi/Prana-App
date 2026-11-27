package com.shivavashi.prana.database.di

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.shivavashi.prana.database.PranaDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val driverModule: Module = module {
    single<SqlDriver> {
        AndroidSqliteDriver(
            schema = PranaDatabase.Schema,
            context = androidContext(),
            name = "prana.db",
        )
    }
}
