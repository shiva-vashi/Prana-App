package com.shivavashi.prana.feature.widget.di

import com.shivavashi.prana.domain.repository.WidgetButtonsRepository
import com.shivavashi.prana.model.WidgetButtons
import org.koin.core.module.Module
import org.koin.dsl.module

actual val widgetButtonsModule: Module = module {
    single<WidgetButtonsRepository> { NoWidgets }
}

/** Prana has no widgets on iOS, so a backup made on Android restores there without their buttons. */
private object NoWidgets : WidgetButtonsRepository {
    override fun placed(): List<WidgetButtons> = emptyList()

    override fun restore(saved: List<WidgetButtons>) = Unit

    override fun reset() = Unit
}
