package com.shivavashi.prana.feature.crash.di

import com.shivavashi.prana.feature.crash.AndroidCrashReportPlatform
import com.shivavashi.prana.feature.crash.CrashReportPlatform
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val crashReportPlatformModule: Module = module {
    single<CrashReportPlatform> { AndroidCrashReportPlatform(androidContext()) }
}
