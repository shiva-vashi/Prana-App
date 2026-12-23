package com.shivavashi.prana.feature.counter.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.SaveGroupUseCase
import com.shivavashi.prana.domain.usecase.SetGroupsForCountUseCase
import com.shivavashi.prana.feature.counter.common.toUiError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Saves which groups one count is in, for the counter page. [CounterViewModel] opens and closes its dialogs. */
class CountGroupsViewModel(
    private val countId: Long,
    private val setGroups: SetGroupsForCountUseCase,
    private val saveGroup: SaveGroupUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(CountGroupsState())
    val state: StateFlow<CountGroupsState> = _state.asStateFlow()

    fun onIntent(intent: CountGroupsIntent) {
        when (intent) {
            is CountGroupsIntent.SaveGroups -> runWrite { setGroups(countId, intent.groupIds) }
            is CountGroupsIntent.CreateGroup ->
                runWrite { saveGroup(null, intent.input.copy(countIds = intent.input.countIds + countId)) }
            CountGroupsIntent.DismissError -> _state.update { it.copy(error = null) }
        }
    }

    private fun runWrite(action: suspend () -> Outcome<*>) {
        viewModelScope.launch {
            val outcome = action()
            if (outcome is Outcome.Failure) _state.update { it.copy(error = outcome.error.toUiError()) }
        }
    }
}
