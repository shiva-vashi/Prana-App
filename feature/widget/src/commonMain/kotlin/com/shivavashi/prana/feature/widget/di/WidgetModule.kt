package com.shivavashi.prana.feature.widget.di

import com.shivavashi.prana.feature.widget.IncomingShortcuts
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val widgetModule = module {
    includes(widgetButtonsModule)
    singleOf(::IncomingShortcuts)
}
