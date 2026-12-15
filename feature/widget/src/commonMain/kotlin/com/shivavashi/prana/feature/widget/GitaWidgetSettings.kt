package com.shivavashi.prana.feature.widget

/** The widget's colours: follow the phone, or always light or dark. */
enum class WidgetTheme { SYSTEM, LIGHT, DARK }

/**
 * How often the widget changes its verse on its own. Android wakes a widget at
 * most every 30 minutes, so that is the shortest choice; [MANUAL] changes it
 * only when the ↻ button (or "Next verse" in the app) is tapped.
 */
enum class RefreshInterval(val minutes: Long?) {
    MINUTES_30(30),
    HOURLY(60),
    HOURS_6(360),
    DAILY(1_440),
    MANUAL(null),
}

/** The parts of a verse the widget can show. */
enum class DisplayField { REFERENCE, TRANSLATION, EXPLANATION, WORD_MEANINGS }

/** Everything the user can set for the Bhagavad Gita home-screen widget. */
data class GitaWidgetSettings(
    val theme: WidgetTheme = WidgetTheme.SYSTEM,
    val showReference: Boolean = true,
    val showTranslation: Boolean = true,
    val showExplanation: Boolean = false,
    val showWordMeanings: Boolean = false,
    val interval: RefreshInterval = RefreshInterval.MINUTES_30,
) {
    fun shows(field: DisplayField): Boolean = when (field) {
        DisplayField.REFERENCE -> showReference
        DisplayField.TRANSLATION -> showTranslation
        DisplayField.EXPLANATION -> showExplanation
        DisplayField.WORD_MEANINGS -> showWordMeanings
    }

    /**
     * Turns [field] on or off. The widget always keeps at least one block of
     * verse text (translation, explanation or word meanings), so switching off
     * the last one is ignored.
     */
    fun with(field: DisplayField, on: Boolean): GitaWidgetSettings {
        val next = when (field) {
            DisplayField.REFERENCE -> copy(showReference = on)
            DisplayField.TRANSLATION -> copy(showTranslation = on)
            DisplayField.EXPLANATION -> copy(showExplanation = on)
            DisplayField.WORD_MEANINGS -> copy(showWordMeanings = on)
        }
        return if (next.showsAnyText) next else this
    }

    /** True when at least one block of verse text is shown. */
    val showsAnyText: Boolean get() = showTranslation || showExplanation || showWordMeanings
}

/** One verse with everything the widget can show of it. */
data class GitaVerse(
    val chapter: Int,
    val verse: Int,
    val translation: String,
    val explanation: String = "",
    val wordMeanings: String = "",
) {
    /** "2.47": the usual way to cite a Gita verse. */
    val reference: String get() = "$chapter.$verse"
}

/** Decides when the widget's periodic wake-up should bring a new verse. */
object RefreshPolicy {

    /**
     * Android's 30-minute wake-ups are inexact and can arrive a little early;
     * this much slack keeps a 30-minute interval from slipping to an hour.
     */
    private const val GRACE_MILLIS = 5 * 60_000L
    private const val MILLIS_PER_MINUTE = 60_000L

    /**
     * True when a new verse is due: nothing has been shown yet, or [interval]
     * has passed since [lastChangedMillis]. [RefreshInterval.MANUAL] is never due
     * once a verse is showing.
     */
    fun isDue(lastChangedMillis: Long?, nowMillis: Long, interval: RefreshInterval): Boolean {
        val minutes = interval.minutes
        return when {
            lastChangedMillis == null -> true
            minutes == null -> false
            else -> nowMillis - lastChangedMillis >= minutes * MILLIS_PER_MINUTE - GRACE_MILLIS
        }
    }
}
