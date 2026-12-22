package com.shivavashi.prana.feature.lotus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.EditLotusTotalUseCase
import com.shivavashi.prana.domain.usecase.Lotus
import com.shivavashi.prana.domain.usecase.MarkLotusSeenUseCase
import com.shivavashi.prana.domain.usecase.ObserveLotusUseCase
import com.shivavashi.prana.domain.usecase.SettleVowsUseCase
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

    /** The pond has shown its growth up to this total. */
    data class Seen(val total: Long) : LotusIntent

    /** Makes the pond's total [total]; null goes back to the recorded japa. */
    data class SetTotal(val total: Long?) : LotusIntent
    data object DismissError : LotusIntent
}

/** For the pond and for its summary; each page has its own. */
class LotusViewModel(
    observe: ObserveLotusUseCase,
    private val edit: EditLotusTotalUseCase,
    private val markSeen: MarkLotusSeenUseCase,
    private val settleVows: SettleVowsUseCase,
) : ViewModel() {

    private val hasError = MutableStateFlow(false)

    val state: StateFlow<LotusState> = combine(observe(), hasError, ::LotusState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), LotusState())

    fun onIntent(intent: LotusIntent) {
        when (intent) {
            // A vow may have finished since the Sankalpa page was last open; its lamp belongs here.
            LotusIntent.Shown -> viewModelScope.launch { settleVows() }
            // If this can't be saved, the growth is shown once more: nothing to tell the user.
            is LotusIntent.Seen -> viewModelScope.launch { markSeen(intent.total) }
            is LotusIntent.SetTotal ->
                viewModelScope.launch { if (edit(intent.total) is Outcome.Failure) hasError.value = true }
            LotusIntent.DismissError -> hasError.value = false
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
