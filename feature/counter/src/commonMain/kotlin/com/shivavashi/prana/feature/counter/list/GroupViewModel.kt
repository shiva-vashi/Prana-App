package com.shivavashi.prana.feature.counter.list

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.flow.WhilePageIsOpen
import com.shivavashi.prana.domain.usecase.ObserveCountListUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** MVI holder for one group's page. What it shares with the list is in [PageChanges]. */
class GroupViewModel(
    groupId: Long,
    observeList: ObserveCountListUseCase,
    observeSettings: ObserveCounterSettingsUseCase,
    private val counts: CountActions,
    groups: GroupActions,
    private val clock: Clock,
    private val timeZone: TimeZoneProvider,
    saved: SavedStateHandle,
) : ViewModel() {

    private val page = PageChanges(viewModelScope, counts, groups, saved)

    val state: StateFlow<GroupState> = combine(observeList(), observeSettings(), page.state) { all, settings, page ->
        val everyGroup = all.groups + all.completed
        GroupState(
            progress = everyGroup.find { it.group.id == groupId },
            counts = all.all,
            groups = everyGroup,
            settings = settings,
            isLoading = false,
            dialog = page.dialog as? PageDialog,
            lastDeleted = page.lastDeleted,
            error = page.error,
        )
    }.stateIn(viewModelScope, WhilePageIsOpen, GroupState())

    fun onIntent(intent: GroupIntent) {
        when (intent) {
            GroupIntent.NewCount -> addCount()
            is PageIntent -> page.onIntent(intent)
        }
    }

    /** Asked for on the page, so [state] is current. */
    private fun addCount() {
        val current = state.value
        val group = current.progress ?: return
        page.write { counts.create(clock.now().toLocalDateTime(timeZone.current()), current.counts, group) }
    }
}
