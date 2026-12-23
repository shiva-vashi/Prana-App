package com.shivavashi.prana.feature.silence.di

import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.feature.silence.SilenceFormViewModel
import com.shivavashi.prana.feature.silence.SilenceInsightsViewModel
import com.shivavashi.prana.feature.silence.SilenceKeeper
import com.shivavashi.prana.feature.silence.SilenceShortcuts
import com.shivavashi.prana.feature.silence.SilenceViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

/** Each platform adds its own [com.shivavashi.prana.feature.silence.SilenceAlarm]. */
val silenceModule = module {
    singleOf(::SilenceShortcuts) bind ShortcutSource::class
    singleOf(::SilenceKeeper)
    viewModelOf(::SilenceViewModel)
    viewModelOf(::SilenceFormViewModel)
    viewModelOf(::SilenceInsightsViewModel)
}
