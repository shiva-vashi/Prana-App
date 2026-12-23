package com.shivavashi.prana.feature.counter.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.GroupLinkResult
import com.shivavashi.prana.domain.usecase.ObserveCountListUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.TimeZoneProvider
import com.shivavashi.prana.domain.usecase.UpdateCounterSettingsUseCase
import com.shivavashi.prana.feature.counter.common.defaultCountTitle
import com.shivavashi.prana.feature.counter.common.toUiError
import com.shivavashi.prana.model.SharedGroup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * MVI holder for the count list and for each group page: sorted counts and groups, dialogs, delete + undo.
 * It owns what is on screen; [CountActions] and [GroupActions] do the saving.
 */
@Suppress("CyclomaticComplexMethod")
class CountListViewModel(
    observeList: ObserveCountListUseCase,
    observeSettings: ObserveCounterSettingsUseCase,
    private val updateSettings: UpdateCounterSettingsUseCase,
    private val counts: CountActions,
    private val groups: GroupActions,
    private val clock: Clock,
    private val timeZone: TimeZoneProvider,
) : ViewModel() {

    private val _state = MutableStateFlow(CountListState())
    val state: StateFlow<CountListState> = _state.asStateFlow()

    init {
        combine(observeList(), observeSettings()) { overview, settings -> overview to settings }
            .onEach { (overview, settings) ->
                _state.update { it.copy(overview = overview, settings = settings, isLoading = false) }
            }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: CountListIntent) {
        when (intent) {
            is CountListIntent.OpenDialog -> _state.update { it.copy(dialog = intent.dialog) }
            CountListIntent.DismissDialog -> closeDialog()
            CountListIntent.Shown -> runWrite { counts.completeReached() }
            is CountListIntent.NewCount -> runWrite { createCount(intent.groupId, intent.open) }
            CountListIntent.CountOpened -> _state.update { it.copy(openCountId = null) }
            is CountListIntent.OpenGroupLink -> viewModelScope.launch { openLink(intent.text) }
            is CountListIntent.AddSharedGroup -> {
                closeDialog()
                runWrite { addShared(intent.group) }
            }
            CountListIntent.NoticeShown -> _state.update { it.copy(notice = null) }
            is CountChange -> {
                closeDialog()
                runWrite { counts.apply(intent) }
            }
            is GroupChange -> {
                closeDialog()
                runWrite { groups.apply(intent) }
            }
            is CountListIntent.SaveGlobalSettings -> {
                closeDialog()
                runWrite { updateSettings { saved -> intent.settings.copy(sort = saved.sort) } }
            }
            is CountListIntent.SetSort -> runWrite { updateSettings { it.copy(sort = intent.sort) } }
            is CountListIntent.Delete -> {
                _state.update { it.copy(lastDeleted = intent.count, dialog = null) }
                runWrite { counts.delete(intent.count) }
            }
            CountListIntent.UndoDelete -> {
                val deleted = _state.value.lastDeleted ?: return
                _state.update { it.copy(lastDeleted = null) }
                runWrite { counts.restore(deleted) }
            }
            CountListIntent.ClearDeleted -> _state.update { it.copy(lastDeleted = null) }
            CountListIntent.DismissError -> _state.update { it.copy(error = null) }
        }
    }

    /** Creates the count with defaults, in the group it was made from, then opens it if asked. */
    private suspend fun createCount(groupId: Long?, open: Boolean): Outcome<*> {
        val current = _state.value
        val title = defaultCountTitle(
            clock.now().toLocalDateTime(timeZone.current()),
            current.counts.map { it.title },
        )
        val created = counts.create(title, goal = groupId?.let { current.group(it)?.dailyPace }, groupId = groupId)
        if (open && created is Outcome.Success) _state.update { it.copy(openCountId = created.value) }
        return created
    }

    private suspend fun openLink(text: String) {
        when (val link = groups.readLink(text)) {
            is GroupLinkResult.New -> _state.update { it.copy(dialog = ListDialog.AddSharedGroup(link.group)) }
            is GroupLinkResult.AlreadyExists -> _state.update { it.copy(notice = ListNotice.GroupExists(link.name)) }
            GroupLinkResult.NotALink -> _state.update { it.copy(notice = ListNotice.NotALink) }
        }
    }

    private suspend fun addShared(group: SharedGroup): Outcome<*> {
        val saved = groups.addShared(group)
        if (saved is Outcome.Success) _state.update { it.copy(notice = ListNotice.GroupAdded(group.name)) }
        return saved
    }

    private fun closeDialog() = _state.update { it.copy(dialog = null) }

    private fun runWrite(action: suspend () -> Outcome<*>) {
        viewModelScope.launch {
            val outcome = action()
            if (outcome is Outcome.Failure) _state.update { it.copy(error = outcome.error.toUiError()) }
        }
    }
}
