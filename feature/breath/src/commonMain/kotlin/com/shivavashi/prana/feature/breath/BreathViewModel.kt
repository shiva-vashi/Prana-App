package com.shivavashi.prana.feature.breath

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.domain.usecase.GetBreathChoicesUseCase
import com.shivavashi.prana.domain.usecase.ObserveCounterSettingsUseCase
import com.shivavashi.prana.domain.usecase.SaveBreathChoicesUseCase
import com.shivavashi.prana.model.BreathChoices
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

enum class BreathStatus { SETUP, RUNNING, PAUSED, FINISHED }

data class BreathState(
    val pattern: BreathPattern = BreathPattern.EVEN,
    /** As typed: a number that can have a decimal point, or part of one; can be empty. */
    val typedMinutes: String = SESSION_MINUTES.first().toString(),
    /** The seconds for each side of a box breath, as typed: digits only, can be empty. */
    val typedBoxSeconds: String = DEFAULT_BOX_SECONDS.toString(),
    /** The seconds for the whole chant of an Om, one of [OM_SECONDS]. */
    val omSeconds: Int = DEFAULT_OM_SECONDS,
    val status: BreathStatus = BreathStatus.SETUP,
    val elapsed: Duration = Duration.ZERO,
    /** Grows at the start, at each new phase and at the end; the page vibrates when it does. */
    val cues: Int = 0,
    /** The app's Haptics setting. */
    val haptics: Boolean = false,
) {
    /** Null while what is typed makes no sense; a session can't start then. */
    val minutes: Double?
        get() = typedMinutes.toDoubleOrNull()?.takeIf { it in MIN_SESSION_MINUTES..MAX_SESSION_MINUTES.toDouble() }

    /** Null while what is typed makes no sense; a box breath can't start then. */
    val boxSeconds: Int? get() = typedBoxSeconds.toIntOrNull()?.takeIf { it in BOX_SECONDS }
    val rhythm: BreathRhythm
        get() = pattern.rhythm(boxSeconds ?: DEFAULT_BOX_SECONDS, omSeconds)
    val length: Duration get() = rhythm.sessionLength(minutes ?: 0.0)
    val canStart: Boolean
        get() = status == BreathStatus.PAUSED || status == BreathStatus.SETUP && hasValidChoices
    private val hasValidChoices: Boolean
        get() = minutes != null && (pattern != BreathPattern.BOX || boxSeconds != null)
    val remaining: Duration get() = length - elapsed
    val moment: BreathMoment get() = rhythm.momentAt(elapsed)

    /** What to remember; [last] stands in for a number that makes no sense. */
    fun choices(last: BreathChoices?) = BreathChoices(
        pattern = pattern.name,
        boxSeconds = boxSeconds ?: last?.boxSeconds ?: DEFAULT_BOX_SECONDS,
        omSeconds = omSeconds,
        minutes = minutes ?: last?.minutes ?: SESSION_MINUTES.first().toDouble(),
    )

    /** With what was [remembered], except what can't be chosen (any more). */
    fun with(remembered: BreathChoices) = copy(
        pattern = BreathPattern.entries.find { it.name == remembered.pattern } ?: pattern,
        typedBoxSeconds = remembered.boxSeconds.toString(),
        omSeconds = remembered.omSeconds.takeIf { it in OM_SECONDS } ?: omSeconds,
        typedMinutes = remembered.minutes.toString().removeSuffix(".0"),
    )
}

sealed interface BreathIntent {
    data class ChoosePattern(val pattern: BreathPattern) : BreathIntent
    data class ChangeMinutes(val text: String) : BreathIntent
    data class ChangeBoxSeconds(val text: String) : BreathIntent
    data class ChooseOmSeconds(val seconds: Int) : BreathIntent

    /** Begins a session, or goes on with a paused one. */
    data object Start : BreathIntent
    data object Pause : BreathIntent

    /** Back to choosing, from a paused, running or finished session. */
    data object Stop : BreathIntent
}

/** One breathing session. Time comes from a monotonic clock, so late ticks never add up to drift. */
class BreathViewModel(
    observeSettings: ObserveCounterSettingsUseCase,
    private val getChoices: GetBreathChoicesUseCase,
    private val saveChoices: SaveBreathChoicesUseCase,
    private val timeSource: TimeSource,
) : ViewModel() {

    private val _state = MutableStateFlow(BreathState())
    val state: StateFlow<BreathState> = _state.asStateFlow()

    private var ticker: Job? = null

    /** When the session last started or resumed, and how far it was then. */
    private var startedAt: TimeMark = timeSource.markNow()
    private var elapsedBefore = Duration.ZERO

    init {
        observeSettings()
            .onEach { settings -> _state.update { it.copy(haptics = settings.haptics) } }
            .launchIn(viewModelScope)
        viewModelScope.launch { rememberChoices() }
    }

    /** Goes back to the last choices, then saves each new one. */
    private suspend fun rememberChoices() {
        val untouched = BreathState().choices(last = null)
        var last = getChoices()
        last?.let { remembered ->
            _state.update {
                val isUntouched = it.status == BreathStatus.SETUP && it.choices(last = null) == untouched
                if (isUntouched) it.with(remembered) else it
            }
        }
        _state.collect {
            val now = it.choices(last)
            if (now != (last ?: untouched)) {
                last = now
                saveChoices(now)
            }
        }
    }

    fun onIntent(intent: BreathIntent) {
        val now = _state.value
        when (intent) {
            is BreathIntent.ChoosePattern -> choose { it.copy(pattern = intent.pattern) }
            is BreathIntent.ChangeMinutes -> choose { it.copy(typedMinutes = decimal(intent.text)) }
            is BreathIntent.ChangeBoxSeconds -> choose { it.copy(typedBoxSeconds = digits(intent.text)) }
            is BreathIntent.ChooseOmSeconds -> choose { it.copy(omSeconds = intent.seconds) }
            BreathIntent.Start -> if (now.canStart) run()
            BreathIntent.Pause -> if (now.status == BreathStatus.RUNNING) pause()
            BreathIntent.Stop -> {
                ticker?.cancel()
                _state.update { it.copy(status = BreathStatus.SETUP, elapsed = Duration.ZERO) }
            }
        }
    }

    private fun digits(text: String) = text.withPlainDigits().filter(Char::isDigit).take(MAX_DIGITS)

    /** Hindi and other keyboards type digits of their own, such as ५ for 5. */
    private fun String.withPlainDigits() = map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("")

    /** Some keyboards offer only a comma for the decimals. */
    private fun decimal(text: String): String {
        val number = text.withPlainDigits().replace(',', '.').filter { it.isDigit() || it == '.' }
        return MINUTES_PATTERN.find(number)?.value.orEmpty()
    }

    private fun choose(change: (BreathState) -> BreathState) =
        _state.update { if (it.status == BreathStatus.SETUP) change(it) else it }

    private fun run() {
        _state.update {
            val isNew = it.status == BreathStatus.SETUP
            it.copy(status = BreathStatus.RUNNING, cues = it.cues + if (isNew) 1 else 0)
        }
        elapsedBefore = _state.value.elapsed
        startedAt = timeSource.markNow()
        ticker = viewModelScope.launch {
            while (_state.value.status == BreathStatus.RUNNING) {
                delay(TICK_MS)
                advance()
            }
        }
    }

    private fun pause() {
        ticker?.cancel()
        advance()
        _state.update { if (it.status == BreathStatus.RUNNING) it.copy(status = BreathStatus.PAUSED) else it }
    }

    private fun advance() {
        val elapsed = elapsedBefore + startedAt.elapsedNow()
        _state.update {
            if (elapsed >= it.length) {
                it.copy(status = BreathStatus.FINISHED, elapsed = it.length, cues = it.cues + 1)
            } else {
                val isNewPhase = it.rhythm.momentAt(elapsed).phaseNumber != it.moment.phaseNumber
                it.copy(elapsed = elapsed, cues = it.cues + if (isNewPhase) 1 else 0)
            }
        }
    }
}

/** Enough for the longest side of a box. */
private const val MAX_DIGITS = 2

/** Up to 2 digits, as [MAX_SESSION_MINUTES] has, and 2 decimals. */
private val MINUTES_PATTERN = Regex("""^\d{0,2}(\.\d{0,2})?""")

/** Often enough for the seconds; the circle is smoothed between ticks. */
internal const val TICK_MS = 100L
