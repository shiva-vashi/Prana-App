package com.shivavashi.prana.feature.crash.di

import com.shivavashi.prana.feature.crash.CrashReportViewModel
import com.shivavashi.prana.feature.crash.CrashReports
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val crashModule = module {
    includes(crashReportPlatformModule)
    singleOf(::CrashReports)
    viewModelOf(::CrashReportViewModel)
}
