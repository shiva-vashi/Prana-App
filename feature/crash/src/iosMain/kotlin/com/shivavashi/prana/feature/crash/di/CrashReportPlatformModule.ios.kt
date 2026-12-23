package com.shivavashi.prana.feature.crash.di

import com.shivavashi.prana.feature.crash.CrashReportPlatform
import com.shivavashi.prana.feature.crash.IosCrashReportPlatform
import org.koin.core.module.Module
import org.koin.dsl.module

actual val crashReportPlatformModule: Module = module {
    single<CrashReportPlatform> { IosCrashReportPlatform() }
}
