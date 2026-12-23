package com.shivavashi.prana.feature.shortcuts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.common.flow.WhilePageIsOpen
import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.designsystem.withMoved
import com.shivavashi.prana.domain.usecase.ChangeShortcutsUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.ObserveShortcutsUseCase
import com.shivavashi.prana.model.MAX_SHORTCUTS
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ShortcutsState(
    /** Everything that can be chosen now. */
    val groups: List<ShortcutGroup> = emptyList(),
    /** What Home shows, in order. */
    val chosen: List<AppShortcut> = emptyList(),
    /** False when the user turned them off in Settings. */
    val isOnHome: Boolean = true,
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
) {
    val isFull: Boolean get() = chosen.size >= MAX_SHORTCUTS
}

sealed interface ShortcutsIntent {
    /** Puts a shortcut at the end, or takes it away. */
    data class Choose(val id: String, val isChosen: Boolean) : ShortcutsIntent

    /** Puts a shortcut at the index [to] of those on Home. */
    data class Move(val id: String, val to: Int) : ShortcutsIntent
    data object DismissError : ShortcutsIntent
}

/** For Home's row and for the page to choose it. It knows no feature, only what the [sources] offer. */
class ShortcutsViewModel(
    sources: List<ShortcutSource>,
    observe: ObserveShortcutsUseCase,
    observeSettings: ObserveCounterSettingsUseCase,
    private val change: ChangeShortcutsUseCase,
) : ViewModel() {

    private val hasError = MutableStateFlow(false)

    val state: StateFlow<ShortcutsState> = combine(
        sources.observeGroups(),
        observe(),
        observeSettings(),
        hasError,
    ) { groups, ids, settings, hasError ->
        ShortcutsState(groups, groups.chosen(ids), settings.showShortcuts, isLoading = false, hasError)
    }.stateIn(viewModelScope, WhilePageIsOpen, ShortcutsState())

    fun onIntent(intent: ShortcutsIntent) {
        when (intent) {
            is ShortcutsIntent.Choose -> update { ids ->
                if (intent.isChosen) ids + intent.id else ids - intent.id
            }
            is ShortcutsIntent.Move -> update { it.withMoved(intent.id, intent.to) }
            ShortcutsIntent.DismissError -> hasError.value = false
        }
    }

    /** Leaves out the stored ids that nothing answers to any more, so that they don't take up a place unseen. */
    private fun update(change: (List<String>) -> List<String>) {
        val now = state.value
        if (now.isLoading) return
        val offered = now.groups.flatMap { it.shortcuts }
        val known = offered.map { it.id }.toSet()
        val defaults = offered.filter { it.isDefault }.map { it.id }
        viewModelScope.launch {
            val outcome = this@ShortcutsViewModel.change { stored ->
                change((stored ?: defaults).filter { it in known })
            }
            if (outcome is Outcome.Failure) hasError.value = true
        }
    }
}
