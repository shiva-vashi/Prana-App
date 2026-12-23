package com.shivavashi.prana.feature.silence

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.common.flow.WhilePageIsOpen
import com.shivavashi.prana.domain.usecase.CountThoughtUseCase
import com.shivavashi.prana.domain.usecase.DeleteSilenceUseCase
import com.shivavashi.prana.domain.usecase.EndSilenceUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.ObserveSilenceUseCase
import com.shivavashi.prana.domain.usecase.SaveSilenceUseCase
import com.shivavashi.prana.domain.usecase.StartSilenceUseCase
import com.shivavashi.prana.model.MAX_SILENCE_MINUTES
import com.shivavashi.prana.model.MIN_SILENCE_SECONDS
import com.shivavashi.prana.model.SilenceSession
import com.shivavashi.prana.model.typedDecimal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.Duration

enum class SilenceStatus {
    LOADING,
    SETUP,
    RUNNING,

    /** The time is up and nobody has closed the bell yet. */
    RINGING,

    /** It is over and waits for its form. */
    FORM,
}

data class SilenceState(
    val status: SilenceStatus = SilenceStatus.LOADING,
    /** As typed: a number that can have a decimal point, or part of one; can be empty. */
    val typedMinutes: String = DEFAULT_MINUTES.toString(),
    /** The open sitting; null in [SilenceStatus.SETUP]. */
    val session: SilenceSession? = null,
    val remaining: Duration = Duration.ZERO,
    val form: SilenceForm = SilenceForm(),
    /** The app's Haptics setting. */
    val haptics: Boolean = false,
    val isAllowed: Boolean = true,
    val isExact: Boolean = true,
    val hasError: Boolean = false,
) {
    /** Null while what is typed makes no sense; a silence can't start then. */
    val seconds: Int?
        get() = typedMinutes.toDoubleOrNull()
            ?.let { (it * SECONDS_PER_MINUTE).roundToInt() }
            ?.takeIf { it in MIN_SILENCE_SECONDS..MAX_SILENCE_MINUTES * SECONDS_PER_MINUTE }
}

sealed interface SilenceIntent {
    /** The page came to the front: a permission may have changed in the phone's settings. */
    data object Shown : SilenceIntent
    data class ChangeMinutes(val text: String) : SilenceIntent
    data object Start : SilenceIntent

    /** A thought came during the countdown. */
    data object CountThought : SilenceIntent

    /** Ends the countdown early, or closes its bell. */
    data object End : SilenceIntent
    data class ChangeForm(val form: SilenceForm) : SilenceIntent
    data object Save : SilenceIntent
    data object Discard : SilenceIntent
    data object OpenExactSettings : SilenceIntent
    data object DismissError : SilenceIntent
}

/**
 * The open sitting is in the database and follows the phone's clock, so it goes on while the app is closed.
 * [SilenceKeeper] rings the bell. What was typed comes back after the system closed the app.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LongParameterList")
class SilenceViewModel(
    observe: ObserveSilenceUseCase,
    observeSettings: ObserveCounterSettingsUseCase,
    private val start: StartSilenceUseCase,
    private val countThought: CountThoughtUseCase,
    private val end: EndSilenceUseCase,
    private val save: SaveSilenceUseCase,
    private val delete: DeleteSilenceUseCase,
    private val alarm: SilenceAlarm,
    clock: Clock,
    private val saved: SavedStateHandle,
) : ViewModel() {

    /** What isn't stored. */
    private data class Local(
        /** Null until the user changes it: the last sitting's length is offered then. */
        val typedMinutes: String? = null,
        /** Null until the user changes it: the thoughts counted by tapping are offered then. */
        val form: SilenceForm? = null,
        val isAllowed: Boolean = true,
        val isExact: Boolean = true,
        val hasError: Boolean = false,
    )

    private val local = MutableStateFlow(
        Local(typedMinutes = saved[MINUTES], form = saved.get<String>(FORM)?.let(Json::decodeFromString)),
    )

    private val ticking = observe().flatMapLatest { sessions ->
        flow {
            do {
                emit(sessions to clock.now())
                delay(TICK_MS)
            } while (sessions.any { it.isRunning })
        }
    }

    val state: StateFlow<SilenceState> = combine(ticking, local, observeSettings()) {
            (sessions, now),
            local,
            settings,
        ->
        val open = sessions.firstOrNull { !it.isSaved }
        val remaining = open?.remaining(now) ?: Duration.ZERO
        SilenceState(
            status = when {
                open == null -> SilenceStatus.SETUP
                !open.isRunning -> SilenceStatus.FORM
                remaining > Duration.ZERO -> SilenceStatus.RUNNING
                else -> SilenceStatus.RINGING
            },
            typedMinutes = local.typedMinutes
                ?: sessions.firstOrNull()?.let { minutesText(it.plannedSeconds) }
                ?: DEFAULT_MINUTES.toString(),
            session = open,
            remaining = remaining,
            form = local.form ?: SilenceForm(typedThoughts = (open?.taps?.size ?: 0).toString()),
            haptics = settings.haptics,
            isAllowed = local.isAllowed,
            isExact = local.isExact,
            hasError = local.hasError,
        )
    }.stateIn(viewModelScope, WhilePageIsOpen, SilenceState())

    fun onIntent(intent: SilenceIntent) {
        val now = state.value
        when (intent) {
            SilenceIntent.Shown -> viewModelScope.launch {
                val isAllowed = alarm.isAllowed()
                local.update { it.copy(isAllowed = isAllowed, isExact = alarm.isExact()) }
            }
            is SilenceIntent.ChangeMinutes -> {
                val typed = typedDecimal(intent.text, MINUTES_DIGITS)
                saved[MINUTES] = typed
                local.update { it.copy(typedMinutes = typed) }
            }
            SilenceIntent.Start -> now.seconds?.takeIf { now.status == SilenceStatus.SETUP }?.let { seconds ->
                write { start(seconds) }
            }
            SilenceIntent.CountThought -> tapThought(now)
            SilenceIntent.End -> now.session?.takeIf { it.isRunning }?.let { write { end(it) } }
            is SilenceIntent.ChangeForm -> changeForm(intent.form)
            SilenceIntent.Save -> saveForm(now)
            SilenceIntent.Discard -> now.session?.let { write(clearsForm = true) { delete(it.id) } }
            SilenceIntent.OpenExactSettings -> alarm.openExactSettings()
            SilenceIntent.DismissError -> local.update { it.copy(hasError = false) }
        }
    }

    /** Once the bell rings, a tap is no thought. */
    private fun tapThought(now: SilenceState) {
        val session = now.session?.takeIf { now.status == SilenceStatus.RUNNING } ?: return
        write { countThought(session) }
    }

    private fun saveForm(now: SilenceState) {
        val session = now.session
        val thoughts = now.form.thoughts
        val attempts = now.form.attempts
        if (session == null || thoughts == null || attempts == null) return
        write(clearsForm = true) { save(session.id, thoughts, attempts, now.form.note) }
    }

    private fun changeForm(form: SilenceForm?) {
        saved[FORM] = form?.let(Json::encodeToString)
        local.update { it.copy(form = form) }
    }

    private fun write(clearsForm: Boolean = false, block: suspend () -> Outcome<Unit>) {
        viewModelScope.launch {
            val hasFailed = block() is Outcome.Failure
            local.update { it.copy(hasError = hasFailed) }
            if (clearsForm && !hasFailed) changeForm(null)
        }
    }
}

private const val MINUTES = "minutes"
private const val FORM = "form"

private const val DEFAULT_MINUTES = 10
internal const val SECONDS_PER_MINUTE = 60

private const val HUNDRED = 100

/** As many as [MAX_SILENCE_MINUTES] has. The 2 decimals after them are enough for every whole second. */
private const val MINUTES_DIGITS = 3

/** [seconds] as the user would type it: 600 is "10", 90 is "1.5" and 6 is "0.1". */
private fun minutesText(seconds: Int): String {
    val hundredths = (seconds * HUNDRED / SECONDS_PER_MINUTE.toDouble()).roundToInt()
    val decimals = (hundredths % HUNDRED).toString().padStart(2, '0').trimEnd('0')
    return (hundredths / HUNDRED).toString() + if (decimals.isEmpty()) "" else ".$decimals"
}

private const val TICK_MS = 250L
