package com.shivavashi.prana.analytics.di

import com.shivavashi.prana.analytics.AnalyticsTracker
import com.shivavashi.prana.analytics.CrashReporter
import com.shivavashi.prana.analytics.DebugAnalyticsTracker
import com.shivavashi.prana.analytics.NoOpCrashReporter
import org.koin.dsl.module

/**
 * Vendor-neutral defaults: a no-op crash reporter and a logging analytics
 * tracker. Release builds can override these with real vendor implementations.
 */
val analyticsModule = module {
    single<CrashReporter> { NoOpCrashReporter() }
    single<AnalyticsTracker> { DebugAnalyticsTracker(get()) }
}
