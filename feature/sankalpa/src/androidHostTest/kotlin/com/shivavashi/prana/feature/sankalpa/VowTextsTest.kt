package com.shivavashi.prana.feature.sankalpa

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowTarget
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/** The words for each kind of vow. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class VowTextsTest {

    private val start = LocalDate(2026, 12, 1)
    private val daily = Vow(1, "Kashi", "", listOf("Go"), 12, start, false, keptTurns = 9)
    private val weekly = daily.copy(rhythm = VowRhythm.Weekly(setOf(DayOfWeek.MONDAY)))
    private val anyDay = daily.copy(rhythm = VowRhythm.Monthly(null))
    private val onADay = daily.copy(rhythm = VowRhythm.Monthly(15))
    private val once = daily.copy(rhythm = VowRhythm.Once())

    private fun assertTexts(vararg expected: Pair<String, @Composable () -> String>) = runComposeUiTest {
        var actual = emptyList<String>()
        setContent { actual = expected.map { it.second() } }
        waitForIdle()
        assertEquals(expected.map { it.first }, actual)
    }

    @Test
    fun terms_sayHowOftenAndHowLong() = assertTexts(
        "Every day for 12 days:" to { termsText(daily) },
        "12 weeks, on Mon:" to { termsText(weekly) },
        "12 months, any day of each:" to { termsText(anyDay) },
        "12 months, on day 15 of each:" to { termsText(onADay) },
        "Once, by 12 Dec 2026:" to { termsText(once) },
    )

    @Test
    fun aSharedVow_tellsItsNameAndWhatWasKept() = assertTexts(
        "🙏 Sankalpa complete: Kashi, for 12 days. Days kept: 9 of 12." to { shareText(daily) },
        "🙏 Sankalpa complete: Kashi. Kept: 9 of 12." to { shareText(weekly) },
        "🙏 Sankalpa complete: Kashi." to { shareText(once) },
    )

    @Test
    fun theLastDay_isNamedOnceNoDaysAreLeft() = assertTexts(
        "1 day left" to { daysLeftText(start, LocalDate(2026, 12, 2)) },
        "Last day: 1 Dec 2026" to { daysLeftText(start, start) },
    )

    @Test
    fun aTarget_isCountedInTheUsersWordOrInJapa() {
        val verses = once.copy(rhythm = VowRhythm.Once(VowTarget(700, "verses")), amounts = mapOf(start to 232))
        val japa = once.copy(rhythm = VowRhythm.Once(VowTarget(1_000, unit = null)))
        assertTexts(
            "232 of 700 verses" to { amountText(verses) },
            "700 verses" to { targetText(verses) },
            "1,000 japa" to { targetText(japa) },
        )
    }
}
