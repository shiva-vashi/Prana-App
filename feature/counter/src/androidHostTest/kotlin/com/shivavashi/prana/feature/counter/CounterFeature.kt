package com.shivavashi.prana.feature.counter

import androidx.lifecycle.SavedStateHandle
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.domain.repository.GroupsRepository
import com.shivavashi.prana.domain.repository.SettingsRepository
import com.shivavashi.prana.domain.usecase.AdjustCountUseCase
import com.shivavashi.prana.domain.usecase.CompleteReachedCountsUseCase
import com.shivavashi.prana.domain.usecase.CreateCountUseCase
import com.shivavashi.prana.domain.usecase.CurrentDay
import com.shivavashi.prana.domain.usecase.DeleteCountUseCase
import com.shivavashi.prana.domain.usecase.DeleteGroupUseCase
import com.shivavashi.prana.domain.usecase.ObserveCountDetailUseCase
import com.shivavashi.prana.domain.usecase.ObserveCountListUseCase
import com.shivavashi.prana.domain.usecase.ObserveCountUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.ObserveGroupProgressUseCase
import com.shivavashi.prana.domain.usecase.ReadGroupLinkUseCase
import com.shivavashi.prana.domain.usecase.RenameCountUseCase
import com.shivavashi.prana.domain.usecase.ResetCountUseCase
import com.shivavashi.prana.domain.usecase.ResetGroupUseCase
import com.shivavashi.prana.domain.usecase.RestoreCountUseCase
import com.shivavashi.prana.domain.usecase.SaveGroupUseCase
import com.shivavashi.prana.domain.usecase.SetDoneUseCase
import com.shivavashi.prana.domain.usecase.SetGroupsForCountUseCase
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import com.shivavashi.prana.domain.usecase.UndoResetCountUseCase
import com.shivavashi.prana.domain.usecase.UpdateCountSettingsUseCase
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

    private val countActions = CountActions(
        CreateCountUseCase(repository),
        RenameCountUseCase(repository),
        ResetCountUseCase(repository),
        UndoResetCountUseCase(repository),
        UpdateCountSettingsUseCase(repository),
        DeleteCountUseCase(repository),
        RestoreCountUseCase(repository),
        CompleteReachedCountsUseCase(repository),
    )
    private val groupActions = GroupActions(
        SaveGroupUseCase(groups),
        ResetGroupUseCase(groups),
        DeleteGroupUseCase(groups),
        SetGroupsForCountUseCase(groups),
        ReadGroupLinkUseCase(groups),
    )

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
            ObserveCountUseCase(repository),
            ObserveCounterSettingsUseCase(settings),
            ObserveGroupProgressUseCase(repository, groups, currentDay),
        ),
        AdjustCountUseCase(repository),
        SetDoneUseCase(repository),
        ResetCountUseCase(repository),
        UndoResetCountUseCase(repository),
        UpdateCountSettingsUseCase(repository),
        saved,
    )

    fun countGroups(id: Long) = CountGroupsViewModel(id, SetGroupsForCountUseCase(groups), SaveGroupUseCase(groups))
}
