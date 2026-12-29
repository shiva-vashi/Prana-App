package com.shivavashi.prana.feature.counter.di

import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.feature.counter.JapaShortcuts
import com.shivavashi.prana.feature.counter.deleted.DeletedCountsViewModel
import com.shivavashi.prana.feature.counter.detail.CountGroupsViewModel
import com.shivavashi.prana.feature.counter.detail.CounterViewModel
import com.shivavashi.prana.feature.counter.groups.IncomingGroupLinks
import com.shivavashi.prana.feature.counter.insights.AllInsightsViewModel
import com.shivavashi.prana.feature.counter.insights.CountInsightsViewModel
import com.shivavashi.prana.feature.counter.insights.GroupInsightsViewModel
import com.shivavashi.prana.feature.counter.list.CountActions
import com.shivavashi.prana.feature.counter.list.CountListViewModel
import com.shivavashi.prana.feature.counter.list.GroupActions
import com.shivavashi.prana.feature.counter.list.GroupViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val counterModule = module {
    singleOf(::JapaShortcuts) bind ShortcutSource::class
    singleOf(::IncomingGroupLinks)
    factoryOf(::CountActions)
    factoryOf(::GroupActions)
    viewModelOf(::CountListViewModel)
    viewModelOf(::AllInsightsViewModel)
    viewModelOf(::DeletedCountsViewModel)
    // The id of the count or group is passed with parametersOf(...) from the nav entry.
    viewModelOf(::GroupViewModel)
    viewModelOf(::CounterViewModel)
    viewModelOf(::CountGroupsViewModel)
    viewModelOf(::GroupInsightsViewModel)
    viewModelOf(::CountInsightsViewModel)
}
