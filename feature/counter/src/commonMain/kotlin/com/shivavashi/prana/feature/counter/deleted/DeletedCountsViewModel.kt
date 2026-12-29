package com.shivavashi.prana.feature.counter.deleted

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.common.flow.WhilePageIsOpen
import com.shivavashi.prana.domain.usecase.CountsUseCases
import com.shivavashi.prana.feature.counter.common.UiError
import com.shivavashi.prana.feature.counter.common.toUiError
import com.shivavashi.prana.model.DeletedCount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DeletedCountsState(
    val isLoading: Boolean = true,
    /** The last deleted first. */
    val counts: List<DeletedCount> = emptyList(),
    /** The title of the count that has just come back, until the page has said so. */
    val restored: String? = null,
    val error: UiError? = null,
)

sealed interface DeletedCountsIntent {
    /** Brings a count back under the [title] that the page shows for it. */
    data class Restore(val id: Long, val title: String) : DeletedCountsIntent
    data object MessageShown : DeletedCountsIntent
}

/** The deleted counts, each of which can be brought back. */
class DeletedCountsViewModel(private val useCases: CountsUseCases) : ViewModel() {

    private val message = MutableStateFlow(DeletedCountsState())

    val state: StateFlow<DeletedCountsState> =
        combine(useCases.observeDeleted(), message) { counts, said -> said.copy(isLoading = false, counts = counts) }
            .stateIn(viewModelScope, WhilePageIsOpen, DeletedCountsState())

    fun onIntent(intent: DeletedCountsIntent) {
        when (intent) {
            is DeletedCountsIntent.Restore -> viewModelScope.launch {
                val outcome = useCases.bringBack(intent.id, intent.title)
                message.update {
                    when (outcome) {
                        is Outcome.Success -> it.copy(restored = intent.title, error = null)
                        is Outcome.Failure -> it.copy(restored = null, error = outcome.error.toUiError())
                    }
                }
            }
            DeletedCountsIntent.MessageShown -> message.update { it.copy(restored = null, error = null) }
        }
    }
}
