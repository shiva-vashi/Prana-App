package com.shivavashi.prana.feature.counter

import androidx.lifecycle.SavedStateHandle
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.domain.repository.GroupsRepository
import com.shivavashi.prana.domain.repository.SettingsRepository
import com.shivavashi.prana.domain.usecase.CountsUseCases
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.domain.usecase.GroupUseCases
import com.shivavashi.prana.domain.usecase.ObserveCountDetailUseCase
import com.shivavashi.prana.domain.usecase.ObserveCountListUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.ObserveGroupProgressUseCase
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import com.shivavashi.prana.domain.usecase.UpdateCounterSettingsUseCase
import com.shivavashi.prana.feature.counter.detail.CountGroupsViewModel
import com.shivavashi.prana.feature.counter.detail.CounterViewModel
import com.shivavashi.prana.feature.counter.list.CountActions
import com.shivavashi.prana.feature.counter.list.CountListViewModel
import com.shivavashi.prana.feature.counter.list.GroupActions
import com.shivavashi.prana.feature.counter.list.GroupViewModel
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlin.time.Clock
import kotlin.time.Instant

/** The feature's ViewModels over fakes, on a phone where a new day has just begun. */
internal class CounterFeature(
    private val repository: CountsRepository,
    private val groups: GroupsRepository,
    private val settings: SettingsRepository,
    private val currentDay: CurrentDay,
) {
    private val nearMidnight = object : Clock {
        override fun now() = Instant.parse("2026-11-27T22:05:00Z")
    }
    private val india = TimeZoneProvider { UtcOffset(hours = 5, minutes = 30).asTimeZone() }

    private val counts = CountsUseCases(repository)
    private val countActions = CountActions(counts)
    private val groupActions = GroupActions(GroupUseCases(groups))

    fun list(saved: SavedStateHandle = SavedStateHandle(), saveTo: SettingsRepository = settings) = CountListViewModel(
        ObserveCountListUseCase(repository, groups, settings, currentDay),
        ObserveCounterSettingsUseCase(settings),
        UpdateCounterSettingsUseCase(saveTo),
        countActions,
        groupActions,
        nearMidnight,
        india,
        saved,
    )

    fun group(id: Long, saved: SavedStateHandle = SavedStateHandle()) = GroupViewModel(
        id,
        ObserveCountListUseCase(repository, groups, settings, currentDay),
        ObserveCounterSettingsUseCase(settings),
        countActions,
        groupActions,
        nearMidnight,
        india,
        saved,
    )

    fun counter(id: Long, saved: SavedStateHandle = SavedStateHandle()) = CounterViewModel(
        id,
        ObserveCountDetailUseCase(
            counts,
            ObserveCounterSettingsUseCase(settings),
            ObserveGroupProgressUseCase(repository, groups, currentDay),
        ),
        counts,
        saved,
    )

    fun countGroups(id: Long) = CountGroupsViewModel(id, GroupUseCases(groups))
}
