package com.shivavashi.prana.feature.widget.di

import com.shivavashi.prana.feature.widget.WidgetSettingsViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * The widget page's view model. Its [com.shivavashi.prana.feature.widget.GitaWidgetController]
 * comes from the platform: the Android app shell binds it; iOS has none yet.
 */
val widgetModule = module {
    viewModelOf(::WidgetSettingsViewModel)
}
