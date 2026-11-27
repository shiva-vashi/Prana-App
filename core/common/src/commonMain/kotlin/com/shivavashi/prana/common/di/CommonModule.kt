package com.shivavashi.prana.common.di

import com.shivavashi.prana.common.dispatcher.DefaultDispatcherProvider
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.logging.AppLogger
import com.shivavashi.prana.common.logging.DefaultLogger
import org.koin.dsl.module

/** Cross-cutting singletons every module can depend on. */
val commonModule = module {
    single<DispatcherProvider> { DefaultDispatcherProvider() }
    single<AppLogger> { DefaultLogger() }
}
