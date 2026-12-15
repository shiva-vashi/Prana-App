package com.shivavashi.prana.feature.widget

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GitaWidgetSettingsTest {

    private val minute = 60_000L

    // --- with / shows ---

    @Test
    fun defaults_showReferenceAndTranslationOnly() {
        val settings = GitaWidgetSettings()
        assertTrue(settings.shows(DisplayField.REFERENCE))
        assertTrue(settings.shows(DisplayField.TRANSLATION))
        assertFalse(settings.shows(DisplayField.EXPLANATION))
        assertFalse(settings.shows(DisplayField.WORD_MEANINGS))
    }

    @Test
    fun with_turnsEachFieldOnAndOff() {
        DisplayField.entries.forEach { field ->
            val on = GitaWidgetSettings(showExplanation = true).with(field, true)
            assertTrue(on.shows(field), "$field on")
            val off = on.with(field, false)
            assertFalse(off.shows(field), "$field off")
        }
    }

    @Test
    fun with_ignoresTurningOffTheLastTextBlock() {
        val onlyTranslation = GitaWidgetSettings()
        assertEquals(onlyTranslation, onlyTranslation.with(DisplayField.TRANSLATION, false))
    }

    @Test
    fun with_allowsTurningOffReferenceEvenAlone() {
        val settings = GitaWidgetSettings().with(DisplayField.REFERENCE, false)
        assertFalse(settings.showReference)
        assertTrue(settings.showTranslation)
    }

    @Test
    fun verse_referenceIsChapterDotVerse() {
        assertEquals("2.47", GitaVerse(2, 47, "text").reference)
    }

    // --- RefreshPolicy ---

    @Test
    fun isDue_nothingShownYet_isDueForEveryInterval() {
        RefreshInterval.entries.forEach { interval ->
            assertTrue(RefreshPolicy.isDue(null, 0L, interval), "$interval")
        }
    }

    @Test
    fun isDue_manual_isNeverDueOnceShowing() {
        assertFalse(RefreshPolicy.isDue(0L, 365 * 1_440 * minute, RefreshInterval.MANUAL))
    }

    @Test
    fun isDue_thirtyMinutes_allowsAnEarlyWakeUp() {
        assertTrue(RefreshPolicy.isDue(0L, 29 * minute, RefreshInterval.MINUTES_30))
        assertFalse(RefreshPolicy.isDue(0L, 20 * minute, RefreshInterval.MINUTES_30))
    }

    @Test
    fun isDue_daily_waitsAboutADay() {
        assertFalse(RefreshPolicy.isDue(0L, 12 * 60 * minute, RefreshInterval.DAILY))
        assertTrue(RefreshPolicy.isDue(0L, 1_440 * minute, RefreshInterval.DAILY))
    }

    @Test
    fun isDue_hourlyAndSixHours_matchTheirLength() {
        assertFalse(RefreshPolicy.isDue(0L, 30 * minute, RefreshInterval.HOURLY))
        assertTrue(RefreshPolicy.isDue(0L, 60 * minute, RefreshInterval.HOURLY))
        assertFalse(RefreshPolicy.isDue(0L, 3 * 60 * minute, RefreshInterval.HOURS_6))
        assertTrue(RefreshPolicy.isDue(0L, 6 * 60 * minute, RefreshInterval.HOURS_6))
    }
}
