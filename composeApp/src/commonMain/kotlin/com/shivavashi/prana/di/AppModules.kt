package com.shivavashi.prana.di

import com.shivavashi.prana.analytics.di.analyticsModule
import com.shivavashi.prana.common.di.commonModule
import com.shivavashi.prana.data.di.dataModule
import com.shivavashi.prana.database.di.databaseModule
import com.shivavashi.prana.database.di.driverModule
import com.shivavashi.prana.domain.di.domainModule
import com.shivavashi.prana.feature.backup.di.backupModule
import com.shivavashi.prana.feature.breath.di.breathModule
import com.shivavashi.prana.feature.counter.di.counterModule
import com.shivavashi.prana.feature.crash.di.crashModule
import com.shivavashi.prana.feature.lotus.di.lotusModule
import com.shivavashi.prana.feature.reminder.di.reminderModule
import com.shivavashi.prana.feature.sankalpa.di.sankalpaModule
import com.shivavashi.prana.feature.settings.di.settingsModule
import com.shivavashi.prana.feature.shortcuts.di.shortcutsModule
import com.shivavashi.prana.feature.silence.di.silenceModule
import com.shivavashi.prana.feature.widget.di.widgetModule
import com.shivavashi.prana.home.HomeViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

private val homeModule = module {
    viewModelOf(::HomeViewModel)
}

/**
 * The aggregated Koin graph. Each module contributes its own Koin module; the
 * app assembles them here and starts Koin once at launch. Feature
 * modules append their modules to this list as they are added.
 */
val appModules: List<Module> = listOf(
    commonModule,
    homeModule,
    analyticsModule,
    driverModule,
    databaseModule,
    dataModule,
    domainModule,
    counterModule,
    reminderModule,
    settingsModule,
    backupModule,
    breathModule,
    sankalpaModule,
    lotusModule,
    silenceModule,
    crashModule,
    widgetModule,
    shortcutsModule,
)
