package com.shivavashi.prana.feature.sankalpa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.DeleteVowUseCase
import com.shivavashi.prana.domain.usecase.EndVowUseCase
import com.shivavashi.prana.domain.usecase.ObserveVowsUseCase
import com.shivavashi.prana.domain.usecase.SettleVowsUseCase
import com.shivavashi.prana.domain.usecase.TodayProvider
import com.shivavashi.prana.domain.usecase.VowDays
import com.shivavashi.prana.model.VowProgress
import com.shivavashi.prana.model.VowStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** An active vow and how far it is. */
data class ActiveVow(val item: VowDays, val progress: VowProgress)

data class SankalpaState(
    val active: List<ActiveVow> = emptyList(),
    /** Completed and ended vows, newest first. */
    val closed: List<VowDays> = emptyList(),
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
)

sealed interface SankalpaIntent {
    /** The page came to the front: a new day may have begun, or a vow finished. */
    data object Shown : SankalpaIntent
    data class End(val item: VowDays) : SankalpaIntent
    data class Remove(val vowId: Long) : SankalpaIntent
    data object DismissError : SankalpaIntent
}

class SankalpaViewModel(
    observe: ObserveVowsUseCase,
    private val settle: SettleVowsUseCase,
    private val end: EndVowUseCase,
    private val delete: DeleteVowUseCase,
    private val today: TodayProvider,
) : ViewModel() {

    private val day = MutableStateFlow(today.today())
    private val hasError = MutableStateFlow(false)

    val state: StateFlow<SankalpaState> = combine(observe(), day, hasError) { items, today, error ->
        val (active, closed) = items.partition { it.vow.status == VowStatus.ACTIVE }
        SankalpaState(
            active = active.map { ActiveVow(it, it.progress(today)) },
            closed = closed,
            isLoading = false,
            hasError = error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SankalpaState())

    fun onIntent(intent: SankalpaIntent) {
        when (intent) {
            SankalpaIntent.Shown -> {
                day.value = today.today()
                viewModelScope.launch { settle() }
            }
            is SankalpaIntent.End -> write { end(intent.item) }
            is SankalpaIntent.Remove -> write { delete(intent.vowId) }
            SankalpaIntent.DismissError -> hasError.value = false
        }
    }

    private fun write(block: suspend () -> Outcome<Unit>) {
        viewModelScope.launch { if (block() is Outcome.Failure) hasError.value = true }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
