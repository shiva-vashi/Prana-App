package com.shivavashi.prana.analytics.di

import com.shivavashi.prana.analytics.AnalyticsTracker
import com.shivavashi.prana.analytics.CrashReporter
import com.shivavashi.prana.analytics.CrashReportingLogger
import com.shivavashi.prana.analytics.DebugAnalyticsTracker
import com.shivavashi.prana.analytics.NoOpCrashReporter
import com.shivavashi.prana.common.logging.AppLogger
import com.shivavashi.prana.common.logging.DefaultLogger
import org.koin.dsl.module

/**
 * The app's logger, which also hands errors to the crash reporter, and vendor-neutral defaults: a no-op crash
 * reporter and a logging analytics tracker. Release builds can override these with real vendor implementations.
 */
val analyticsModule = module {
    single<CrashReporter> { NoOpCrashReporter() }
    single<AppLogger> { CrashReportingLogger(DefaultLogger(), get()) }
    single<AnalyticsTracker> { DebugAnalyticsTracker(get()) }
}
