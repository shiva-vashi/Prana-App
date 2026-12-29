package com.shivavashi.prana.feature.crash.di

import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.domain.repository.CrashReportEraser
import com.shivavashi.prana.feature.crash.CrashReportViewModel
import com.shivavashi.prana.feature.crash.CrashReports
import com.shivavashi.prana.feature.crash.CrashShortcuts
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val crashModule = module {
    includes(crashReportPlatformModule)
    singleOf(::CrashShortcuts) bind ShortcutSource::class
    singleOf(::CrashReports) bind CrashReportEraser::class
    viewModelOf(::CrashReportViewModel)
}
