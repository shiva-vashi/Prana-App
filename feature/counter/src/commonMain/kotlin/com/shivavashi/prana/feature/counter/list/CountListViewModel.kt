package com.shivavashi.prana.feature.counter.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.CompleteReachedCountsUseCase
import com.shivavashi.prana.domain.usecase.CreateCountUseCase
import com.shivavashi.prana.domain.usecase.DeleteCountUseCase
import com.shivavashi.prana.domain.usecase.DeleteGroupUseCase
import com.shivavashi.prana.domain.usecase.GroupInput
import com.shivavashi.prana.domain.usecase.GroupLinkResult
import com.shivavashi.prana.domain.usecase.ObserveCountListUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.ReadGroupLinkUseCase
import com.shivavashi.prana.domain.usecase.RenameCountUseCase
import com.shivavashi.prana.domain.usecase.ResetCountUseCase
import com.shivavashi.prana.domain.usecase.ResetGroupUseCase
import com.shivavashi.prana.domain.usecase.RestoreCountUseCase
import com.shivavashi.prana.domain.usecase.SaveGroupUseCase
import com.shivavashi.prana.domain.usecase.SetGroupCollapsedUseCase
import com.shivavashi.prana.domain.usecase.SetGroupsForCountUseCase
import com.shivavashi.prana.domain.usecase.UpdateCountSettingsUseCase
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
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** MVI holder for the count list: sorted counts, dialogs, delete + undo. */
@Suppress("LongParameterList", "CyclomaticComplexMethod")
class CountListViewModel(
    observeList: ObserveCountListUseCase,
    observeSettings: ObserveCounterSettingsUseCase,
    private val create: CreateCountUseCase,
    private val rename: RenameCountUseCase,
    private val reset: ResetCountUseCase,
    private val updateCountSettings: UpdateCountSettingsUseCase,
    private val updateSettings: UpdateCounterSettingsUseCase,
    private val delete: DeleteCountUseCase,
    private val restore: RestoreCountUseCase,
    private val saveGroup: SaveGroupUseCase,
    private val setGroupCollapsed: SetGroupCollapsedUseCase,
    private val resetGroup: ResetGroupUseCase,
    private val deleteGroup: DeleteGroupUseCase,
    private val setGroupsForCount: SetGroupsForCountUseCase,
    private val completeReached: CompleteReachedCountsUseCase,
    private val readGroupLink: ReadGroupLinkUseCase,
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
            CountListIntent.Shown -> runWrite { completeReached() }
            is CountListIntent.NewCount -> runWrite { createCount(intent.groupId, intent.open) }
            CountListIntent.CountOpened -> _state.update { it.copy(openCountId = null) }
            is CountListIntent.OpenGroupLink -> viewModelScope.launch { openLink(intent.text) }
            CountListIntent.NoticeShown -> _state.update { it.copy(notice = null) }
            is CountListIntent.Rename -> {
                closeDialog()
                runWrite { rename(intent.id, intent.title) }
            }
            is CountListIntent.ConfirmReset -> {
                closeDialog()
                runWrite { reset(intent.id) }
            }
            is CountListIntent.SaveCountSettings -> {
                closeDialog()
                runWrite { updateCountSettings(intent.id, intent.goal, intent.view, intent.sound, intent.haptics) }
            }
            is CountListIntent.SaveGlobalSettings -> {
                closeDialog()
                val current = _state.value.settings
                runWrite { updateSettings(intent.settings.copy(sort = current.sort)) }
            }
            is CountListIntent.SetSort -> {
                val current = _state.value.settings
                runWrite { updateSettings(current.copy(sort = intent.sort)) }
            }
            is CountListIntent.Delete -> {
                _state.update { it.copy(lastDeleted = intent.count, dialog = null) }
                runWrite { delete(intent.count.id) }
            }
            CountListIntent.UndoDelete -> {
                val deleted = _state.value.lastDeleted ?: return
                _state.update { it.copy(lastDeleted = null) }
                runWrite { restore(deleted) }
            }
            CountListIntent.ClearDeleted -> _state.update { it.copy(lastDeleted = null) }
            CountListIntent.DismissError -> _state.update { it.copy(error = null) }
            else -> onGroupIntent(intent)
        }
    }

    private fun onGroupIntent(intent: CountListIntent) {
        when (intent) {
            is CountListIntent.SaveGroup -> {
                closeDialog()
                runWrite { saveGroup(intent.id, intent.input) }
            }
            is CountListIntent.AddSharedGroup -> {
                closeDialog()
                runWrite { addShared(intent.group) }
            }
            is CountListIntent.SetGroupCollapsed -> runWrite { setGroupCollapsed(intent.id, intent.collapsed) }
            is CountListIntent.ConfirmResetGroup -> {
                closeDialog()
                runWrite { resetGroup(intent.id) }
            }
            is CountListIntent.DeleteGroup -> {
                closeDialog()
                runWrite { deleteGroup(intent.id, intent.deleteCounts) }
            }
            is CountListIntent.SaveCountGroups -> {
                closeDialog()
                runWrite { setGroupsForCount(intent.countId, intent.groupIds) }
            }
            else -> Unit
        }
    }

    /** Creates the count with defaults, enrolls it when made from a group, then opens it if asked. */
    private suspend fun createCount(groupId: Long?, open: Boolean): Outcome<*> {
        val current = _state.value
        val title = defaultCountTitle(
            Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()),
            current.counts.map { it.title },
        )
        val goal = groupId?.let { id -> current.allGroups.firstOrNull { it.group.id == id }?.dailyPace }
        val created = create(title, goal)
        if (created !is Outcome.Success) return created
        val enrolled = if (groupId != null) setGroupsForCount(created.value, setOf(groupId)) else created
        if (open && enrolled is Outcome.Success) _state.update { it.copy(openCountId = created.value) }
        return enrolled
    }

    private suspend fun openLink(text: String) {
        when (val link = readGroupLink(text)) {
            is GroupLinkResult.New -> _state.update { it.copy(dialog = ListDialog.AddSharedGroup(link.group)) }
            is GroupLinkResult.AlreadyExists -> _state.update { it.copy(notice = ListNotice.GroupExists(link.name)) }
            GroupLinkResult.NotALink -> _state.update { it.copy(notice = ListNotice.NotALink) }
        }
    }

    private suspend fun addShared(group: SharedGroup): Outcome<*> {
        val input = with(group) { GroupInput(name, description, target, targetDate, countIds = emptySet()) }
        val saved = saveGroup(null, input)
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
