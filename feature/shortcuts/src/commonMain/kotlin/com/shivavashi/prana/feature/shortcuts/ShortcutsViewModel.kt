package com.shivavashi.prana.feature.shortcuts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.common.flow.WhilePageIsOpen
import com.shivavashi.prana.designsystem.shortcut.AppShortcut
import com.shivavashi.prana.designsystem.shortcut.ShortcutSource
import com.shivavashi.prana.domain.usecase.ChangeShortcutsUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.ObserveShortcutsUseCase
import com.shivavashi.prana.model.MAX_SHORTCUTS
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

/** The shortcuts under one heading; a null [title] is "More". */
data class ShortcutGroup(val title: StringResource?, val shortcuts: List<AppShortcut>)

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

    /** Swaps a shortcut with the one before it, or after it. */
    data class Move(val id: String, val isEarlier: Boolean) : ShortcutsIntent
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
        groups(sources.sortedBy { it.order }),
        observe(),
        observeSettings(),
        hasError,
    ) { groups, ids, settings, hasError ->
        val offered = groups.flatMap { it.shortcuts }
        val chosen = if (ids == null) {
            offered.filter { it.isDefault }
        } else {
            ids.mapNotNull { id -> offered.find { it.id == id } }
        }
        ShortcutsState(groups, chosen.take(MAX_SHORTCUTS), settings.showShortcuts, isLoading = false, hasError)
    }.stateIn(viewModelScope, WhilePageIsOpen, ShortcutsState())

    private fun groups(sources: List<ShortcutSource>): Flow<List<ShortcutGroup>> =
        combine(sources.map { it.observe() }) { offered ->
            val (titled, others) = sources.zip(offered).partition { (source, _) -> source.title != null }
            val more = ShortcutGroup(title = null, others.flatMap { (_, shortcuts) -> shortcuts })
            (titled.map { (source, shortcuts) -> ShortcutGroup(source.title, shortcuts) } + more)
                .filter { it.shortcuts.isNotEmpty() }
        }

    fun onIntent(intent: ShortcutsIntent) {
        when (intent) {
            is ShortcutsIntent.Choose -> update { ids ->
                if (intent.isChosen) ids + intent.id else ids - intent.id
            }
            is ShortcutsIntent.Move -> update { ids ->
                val from = ids.indexOf(intent.id)
                val to = if (intent.isEarlier) from - 1 else from + 1
                if (from < 0 || to !in ids.indices) ids else ids.toMutableList().apply { add(to, removeAt(from)) }
            }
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
