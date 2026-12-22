package com.shivavashi.prana.feature.lotus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.ChooseLotusSourceUseCase
import com.shivavashi.prana.domain.usecase.Lotus
import com.shivavashi.prana.domain.usecase.ObserveLotusUseCase
import com.shivavashi.prana.domain.usecase.SettleVowsUseCase
import com.shivavashi.prana.model.JapaSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LotusState(
    /** Null until it is loaded. */
    val lotus: Lotus? = null,
    val hasError: Boolean = false,
)

sealed interface LotusIntent {
    /** The page came to the front. */
    data object Shown : LotusIntent
    data class Choose(val source: JapaSource) : LotusIntent
    data object DismissError : LotusIntent
}

class LotusViewModel(
    observe: ObserveLotusUseCase,
    private val choose: ChooseLotusSourceUseCase,
    private val settleVows: SettleVowsUseCase,
) : ViewModel() {

    private val hasError = MutableStateFlow(false)

    val state: StateFlow<LotusState> = combine(observe(), hasError, ::LotusState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), LotusState())

    fun onIntent(intent: LotusIntent) {
        when (intent) {
            // A vow may have finished since the Sankalpa page was last open; its golden flower belongs here.
            LotusIntent.Shown -> viewModelScope.launch { settleVows() }
            is LotusIntent.Choose ->
                viewModelScope.launch { if (choose(intent.source) is Outcome.Failure) hasError.value = true }
            LotusIntent.DismissError -> hasError.value = false
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
