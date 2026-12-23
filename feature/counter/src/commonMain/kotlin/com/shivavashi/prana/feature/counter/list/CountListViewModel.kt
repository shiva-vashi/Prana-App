package com.shivavashi.prana.feature.counter.list

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.common.flow.WhilePageIsOpen
import com.shivavashi.prana.domain.usecase.GroupLinkResult
import com.shivavashi.prana.domain.usecase.ObserveCountListUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import com.shivavashi.prana.domain.usecase.UpdateCounterSettingsUseCase
import com.shivavashi.prana.model.SharedGroup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** MVI holder for the count list: sorted counts and groups. What it shares with a group's page is in [PageChanges]. */
class CountListViewModel(
    observeList: ObserveCountListUseCase,
    observeSettings: ObserveCounterSettingsUseCase,
    private val updateSettings: UpdateCounterSettingsUseCase,
    private val counts: CountActions,
    private val groups: GroupActions,
    private val clock: Clock,
    private val timeZone: TimeZoneProvider,
    saved: SavedStateHandle,
) : ViewModel() {

    /** What isn't stored and only the list has. */
    private data class Local(val openCountId: Long? = null, val notice: ListNotice? = null)

    private val local = MutableStateFlow(Local())
    private val page = PageChanges(viewModelScope, counts, groups, saved)

    val state: StateFlow<CountListState> = combine(observeList(), observeSettings(), page.state, local) {
            overview,
            settings,
            page,
            local,
        ->
        CountListState(
            overview = overview,
            settings = settings,
            isLoading = false,
            dialog = page.dialog,
            lastDeleted = page.lastDeleted,
            error = page.error,
            openCountId = local.openCountId,
            notice = local.notice,
        )
    }.stateIn(viewModelScope, WhilePageIsOpen, CountListState())

    fun onIntent(intent: CountListIntent) {
        when (intent) {
            is PageIntent -> page.onIntent(intent)
            CountListIntent.Shown -> page.write { counts.completeReached() }
            is CountListIntent.NewCount -> page.write { createCount(intent.groupId) }
            CountListIntent.CountOpened -> local.update { it.copy(openCountId = null) }
            is CountListIntent.OpenGroupLink -> viewModelScope.launch { openLink(intent.text) }
            is CountListIntent.AddSharedGroup -> {
                page.show(null)
                page.write { addShared(intent.group) }
            }
            CountListIntent.NoticeShown -> local.update { it.copy(notice = null) }
            is CountListIntent.SaveGlobalSettings -> {
                page.show(null)
                page.write { updateSettings { saved -> intent.settings.copy(sort = saved.sort) } }
            }
            is CountListIntent.SetSort -> page.write { updateSettings { it.copy(sort = intent.sort) } }
        }
    }

    /** Creates the count, in the group it was made from, and opens it. Asked for on the page, so [state] is current. */
    private suspend fun createCount(groupId: Long?): Outcome<*> {
        val current = state.value
        val now = clock.now().toLocalDateTime(timeZone.current())
        val created = counts.create(now, current.counts, groupId?.let(current::group))
        if (created is Outcome.Success) local.update { it.copy(openCountId = created.value) }
        return created
    }

    private suspend fun openLink(text: String) {
        when (val link = groups.readLink(text)) {
            is GroupLinkResult.New -> page.show(ListDialog.AddSharedGroup(link.group))
            is GroupLinkResult.AlreadyExists -> local.update { it.copy(notice = ListNotice.GroupExists(link.name)) }
            GroupLinkResult.NotALink -> local.update { it.copy(notice = ListNotice.NotALink) }
        }
    }

    private suspend fun addShared(group: SharedGroup): Outcome<*> {
        val saved = groups.addShared(group)
        if (saved is Outcome.Success) local.update { it.copy(notice = ListNotice.GroupAdded(group.name)) }
        return saved
    }
}
