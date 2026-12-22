package com.shivavashi.prana.feature.lotus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.domain.usecase.ObserveLotusUseCase
import com.shivavashi.prana.domain.usecase.SettleVowsUseCase
import com.shivavashi.prana.model.LotusGrowth
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The lotus's growth; null until it is loaded. */
class LotusViewModel(observe: ObserveLotusUseCase, private val settleVows: SettleVowsUseCase) : ViewModel() {

    val state: StateFlow<LotusGrowth?> =
        observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** A vow may have finished since the Sankalpa page was last open; its golden flower belongs here. */
    fun onShown() {
        viewModelScope.launch { settleVows() }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
