package com.shivavashi.prana.analytics.di

import com.shivavashi.prana.analytics.CrashReporter
import com.shivavashi.prana.analytics.CrashReportingLogger
import com.shivavashi.prana.analytics.NoOpCrashReporter
import com.shivavashi.prana.common.logging.AppLogger
import com.shivavashi.prana.common.logging.DefaultLogger
import org.koin.dsl.module

/**
 * The app's logger, which also hands errors to the crash reporter, and a crash reporter that does nothing. A real
 * vendor would take its place here.
 */
val analyticsModule = module {
    single<CrashReporter> { NoOpCrashReporter() }
    single<AppLogger> { CrashReportingLogger(DefaultLogger(), get()) }
}
