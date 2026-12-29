package com.shivavashi.prana.feature.backup.cleanup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.common.flow.WhilePageIsOpen
import com.shivavashi.prana.domain.usecase.CleanupUseCases
import com.shivavashi.prana.model.CleanupAmounts
import com.shivavashi.prana.model.CleanupPart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What to tell the user once something was to be erased. */
enum class CleanupMessage { ERASED, FAILED }

data class CleanupState(
    /** Null until it is known. */
    val amounts: CleanupAmounts? = null,
    /** Nothing at first, so that nobody erases what they didn't choose. */
    val chosen: Set<CleanupPart> = emptySet(),
    /** The last question is open. */
    val isAsking: Boolean = false,
    val isBusy: Boolean = false,
    val message: CleanupMessage? = null,
) {
    val isEverything: Boolean get() = chosen.size == CleanupPart.entries.size
    val canErase: Boolean get() = chosen.isNotEmpty() && !isBusy
}

sealed interface CleanupIntent {
    data class Choose(val part: CleanupPart, val isChosen: Boolean) : CleanupIntent
    data class ChooseEverything(val isChosen: Boolean) : CleanupIntent

    /** Opens the last question. */
    data object Ask : CleanupIntent
    data object Cancel : CleanupIntent
    data object Erase : CleanupIntent
    data object MessageShown : CleanupIntent
}

/** Erases the parts of the app's data that the user ticks, after one more question. */
class CleanupViewModel(private val useCases: CleanupUseCases) : ViewModel() {

    private val page = MutableStateFlow(CleanupState())

    val state: StateFlow<CleanupState> =
        combine(useCases.observeAmounts(), page) { amounts, state -> state.copy(amounts = amounts) }
            .stateIn(viewModelScope, WhilePageIsOpen, CleanupState())

    fun onIntent(intent: CleanupIntent) {
        when (intent) {
            is CleanupIntent.Choose ->
                page.update {
                    it.copy(chosen = if (intent.isChosen) it.chosen + intent.part else it.chosen - intent.part)
                }
            is CleanupIntent.ChooseEverything ->
                page.update { it.copy(chosen = if (intent.isChosen) CleanupPart.entries.toSet() else emptySet()) }
            CleanupIntent.Ask -> page.update { it.copy(isAsking = it.canErase) }
            CleanupIntent.Cancel -> page.update { it.copy(isAsking = false) }
            CleanupIntent.Erase -> erase()
            CleanupIntent.MessageShown -> page.update { it.copy(message = null) }
        }
    }

    /** Only what the open question named. */
    fun erase() {
        val asked = page.value
        if (!asked.isAsking || !asked.canErase) return
        page.update { it.copy(isAsking = false, isBusy = true, message = null) }
        viewModelScope.launch {
            // Leaving the page must not stop between the database and the widgets.
            val outcome = withContext(NonCancellable) { useCases.erase(asked.chosen) }
            page.update {
                when (outcome) {
                    is Outcome.Success -> CleanupState(message = CleanupMessage.ERASED)
                    is Outcome.Failure -> it.copy(isBusy = false, message = CleanupMessage.FAILED)
                }
            }
        }
    }
}
