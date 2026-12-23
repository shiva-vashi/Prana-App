package com.shivavashi.prana.feature.counter.di

import com.shivavashi.prana.feature.counter.detail.CounterViewModel
import com.shivavashi.prana.feature.counter.groups.IncomingGroupLinks
import com.shivavashi.prana.feature.counter.insights.CountInsightsViewModel
import com.shivavashi.prana.feature.counter.insights.GroupInsightsViewModel
import com.shivavashi.prana.feature.counter.list.CountActions
import com.shivavashi.prana.feature.counter.list.CountListViewModel
import com.shivavashi.prana.feature.counter.list.GroupActions
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val counterModule = module {
    singleOf(::IncomingGroupLinks)
    factoryOf(::CountActions)
    factoryOf(::GroupActions)
    viewModelOf(::CountListViewModel)
    // countId is passed with parametersOf(...) from the nav entry.
    viewModelOf(::CounterViewModel)
    viewModelOf(::GroupInsightsViewModel)
    viewModelOf(::CountInsightsViewModel)
}
