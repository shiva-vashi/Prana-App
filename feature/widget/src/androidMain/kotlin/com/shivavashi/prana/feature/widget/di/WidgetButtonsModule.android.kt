package com.shivavashi.prana.feature.widget.di

import com.shivavashi.prana.domain.repository.WidgetButtonsRepository
import com.shivavashi.prana.feature.widget.AndroidWidgetButtonsRepository
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val widgetButtonsModule: Module = module {
    single<WidgetButtonsRepository> { AndroidWidgetButtonsRepository(androidContext()) }
}
