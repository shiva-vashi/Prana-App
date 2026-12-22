package com.shivavashi.prana.feature.counter.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.UpdateCounterSettingsUseCase
import com.shivavashi.prana.model.CounterSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsState(
    /** Null until they have loaded. */
    val settings: CounterSettings? = null,
    val saveFailed: Boolean = false,
)

sealed interface SettingsIntent {
    /** Saves [settings] at once: the page has no Save button. */
    data class Change(val settings: CounterSettings) : SettingsIntent
    data object MessageShown : SettingsIntent
}

/** The Settings page: the same settings as the dialog on the Japa page. */
class SettingsViewModel(observe: ObserveCounterSettingsUseCase, private val update: UpdateCounterSettingsUseCase) :
    ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        observe().onEach { saved -> _state.update { it.copy(settings = saved) } }.launchIn(viewModelScope)
    }

    fun onIntent(intent: SettingsIntent) {
        when (intent) {
            is SettingsIntent.Change -> save(intent.settings)
            SettingsIntent.MessageShown -> _state.update { it.copy(saveFailed = false) }
        }
    }

    private fun save(settings: CounterSettings) {
        val before = _state.value.settings
        // Shown at once, so a second change made before this one is saved builds on it.
        _state.update { it.copy(settings = settings) }
        viewModelScope.launch {
            if (update(settings) is Outcome.Failure) _state.update { it.copy(settings = before, saveFailed = true) }
        }
    }
}
