package com.shivavashi.prana.feature.silence

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.common.flow.WhilePageIsOpen
import com.shivavashi.prana.domain.usecase.DeleteSilenceUseCase
import com.shivavashi.prana.domain.usecase.ObserveSilenceUseCase
import com.shivavashi.prana.domain.usecase.SaveSilenceUseCase
import com.shivavashi.prana.model.SilenceSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

data class SilenceFormState(
    /** The sitting that is over and waits for this form; null when none does. */
    val session: SilenceSession? = null,
    val form: SilenceForm = SilenceForm(),
    val hasError: Boolean = false,
)

sealed interface SilenceFormIntent {
    data class Change(val form: SilenceForm) : SilenceFormIntent
    data object Save : SilenceFormIntent
    data object Discard : SilenceFormIntent
    data object DismissError : SilenceFormIntent
}

/** The form that closes a sitting. What was typed comes back after the system closed the app. */
class SilenceFormViewModel(
    observe: ObserveSilenceUseCase,
    private val save: SaveSilenceUseCase,
    private val delete: DeleteSilenceUseCase,
    private val saved: SavedStateHandle,
) : ViewModel() {

    /** What isn't stored. */
    private data class Local(
        /** Null until the user changes it: the thoughts counted by tapping are offered then. */
        val form: SilenceForm? = null,
        val hasError: Boolean = false,
    )

    private val local = MutableStateFlow(Local(form = saved.get<String>(FORM)?.let(Json::decodeFromString)))

    val state: StateFlow<SilenceFormState> = combine(observe(), local) { sessions, local ->
        val ended = sessions.firstOrNull { !it.isSaved && !it.isRunning }
        SilenceFormState(
            session = ended,
            form = local.form ?: SilenceForm(typedThoughts = (ended?.taps?.size ?: 0).toString()),
            hasError = local.hasError,
        )
    }.stateIn(viewModelScope, WhilePageIsOpen, SilenceFormState())

    fun onIntent(intent: SilenceFormIntent) {
        val now = state.value
        when (intent) {
            is SilenceFormIntent.Change -> change(intent.form)
            SilenceFormIntent.Save -> saveForm(now)
            SilenceFormIntent.Discard -> now.session?.let { close { delete(it.id) } }
            SilenceFormIntent.DismissError -> local.update { it.copy(hasError = false) }
        }
    }

    private fun change(form: SilenceForm?) {
        saved[FORM] = form?.let(Json::encodeToString)
        local.update { it.copy(form = form) }
    }

    private fun saveForm(now: SilenceFormState) {
        val session = now.session
        val thoughts = now.form.thoughts
        val attempts = now.form.attempts
        if (session == null || thoughts == null || attempts == null) return
        close { save(session.id, thoughts, attempts, now.form.note) }
    }

    /** Once [write] is done, clears the form, so that the next sitting doesn't start with it. */
    private fun close(write: suspend () -> Outcome<Unit>) {
        viewModelScope.launch {
            val hasFailed = write() is Outcome.Failure
            local.update { it.copy(hasError = hasFailed) }
            if (!hasFailed) change(null)
        }
    }
}

private const val FORM = "form"
