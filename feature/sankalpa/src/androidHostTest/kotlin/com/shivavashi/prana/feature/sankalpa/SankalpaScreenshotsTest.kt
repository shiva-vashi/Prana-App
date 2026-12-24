package com.shivavashi.prana.feature.sankalpa

import androidx.compose.runtime.Composable
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowRhythm
import com.shivavashi.prana.model.VowStatus
import com.shivavashi.prana.model.VowTarget
import com.shivavashi.prana.model.vowProgress
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

/** Visual baselines of the sankalpa pages. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel5)
class SankalpaScreenshotsTest {

    private val start = LocalDate(2026, 12, 1)
    private val today = LocalDate(2026, 12, 12)
    private val vow = Vow(
        id = 1,
        name = "Morning practice",
        intention = "For my family's health",
        actions = listOf("Light the lamp", "Read one shloka", "No sweets"),
        length = 40,
        startDay = start,
        restartOnMiss = false,
        // Day 12: day 5 was missed, and today has two of three.
        done = (0..11).associate {
            start.plus(it, DateTimeUnit.DAY) to when (it) {
                4 -> setOf(0)
                11 -> setOf(0, 1)
                else -> setOf(0, 1, 2)
            }
        },
    )
    private val completed = vow.copy(
        id = 2,
        status = VowStatus.COMPLETED,
        closedDay = LocalDate(2027, 1, 9),
        keptDays = 39,
        missedDays = 1,
    )

    private val kept = vow.copy(id = 3, name = "Evening silence", done = vow.done + (today to setOf(0, 1, 2)))

    private val state get() =
        SankalpaState(listOf(active(), active(kept)), listOf(completed), isLoading = false)

    private fun active(vow: Vow = this.vow, today: LocalDate = this.today) =
        ActiveVow(vow, vowProgress(vow, today), today)

    @Test
    fun today() = shot("sankalpa_list") { SankalpaScreen(state, {}, {}, {}) }

    @Test
    fun oneOpened() = shot("sankalpa_opened") { SankalpaScreen(state, {}, {}, {}, shownVowId = 1) }

    @Test
    fun form() = shot("sankalpa_new", dark = true) {
        NewVowScreen(NewVowState("Morning practice", listOf("Light the lamp", "Read one shloka")), {}, {}, today)
    }

    private val fast = vow.copy(
        id = 4,
        name = "Monday fast",
        intention = "",
        actions = listOf("Fast"),
        length = 16,
        rhythm = VowRhythm.Weekly(setOf(DayOfWeek.MONDAY, DayOfWeek.SATURDAY)),
        done = mapOf(LocalDate(2026, 12, 5) to setOf(0), LocalDate(2026, 12, 7) to setOf(0)),
    )
    private val temple = fast.copy(
        id = 5,
        name = "Temple every month",
        actions = listOf("Visit the temple"),
        length = 12,
        rhythm = VowRhythm.Monthly(day = null),
        done = emptyMap(),
    )
    private val pilgrimage = temple.copy(
        id = 6,
        name = "Kashi",
        actions = listOf("Go to Kashi"),
        length = 83,
        rhythm = VowRhythm.Once(),
    )
    private val gita = temple.copy(
        id = 7,
        name = "Bhagavad Gita",
        intention = "To understand it",
        actions = listOf("verses"),
        length = 50,
        rhythm = VowRhythm.Once(VowTarget(700, countsJapa = false)),
        amounts = mapOf(LocalDate(2026, 12, 10) to 200, LocalDate(2026, 12, 11) to 20, today to 12),
    )
    private val japa = gita.copy(
        id = 8,
        name = "One lakh japa",
        actions = listOf("japa"),
        length = 84,
        rhythm = VowRhythm.Once(VowTarget(100_000, countsJapa = true)),
        amounts = emptyMap(),
        japa = mapOf(today to 27_000L),
    )
    private val otherKinds
        get() = SankalpaState(listOf(fast, temple, pilgrimage, gita, japa).map { active(it) }, isLoading = false)

    @Test
    fun todayWithEveryKind() = shot("sankalpa_kinds_today") { SankalpaScreen(otherKinds, {}, {}, {}) }

    @Test
    fun everyKindInARow() = shot("sankalpa_kinds", dark = true) {
        SankalpaScreen(otherKinds, {}, {}, {}, shownVowId = 4)
    }

    @Test
    fun aNumberOpened() = shot("sankalpa_number") {
        SankalpaScreen(SankalpaState(listOf(active(gita)), isLoading = false), {}, {}, {}, shownVowId = 7)
    }

    @Test
    fun weeklyTerms() = shot("sankalpa_new_week") {
        val terms = VowTerms(RhythmChoice.WEEK, weekdays = setOf(DayOfWeek.MONDAY))
        TermsPage(NewVowState("Monday fast", listOf("Fast"), length = "16", terms = terms), today, {}, {})
    }

    @Test
    fun numberTerms() = shot("sankalpa_new_number") {
        val terms = VowTerms(
            RhythmChoice.DATE,
            hasTarget = true,
            amount = "100000",
            countsJapa = true,
            lastDay = LocalDate(2027, 3, 6),
        )
        TermsPage(NewVowState("One lakh japa", terms = terms), today, {}, {})
    }

    @Test
    fun actions() = shot("sankalpa_new_actions") {
        ActionsPage(NewVowState(actions = listOf("Light the lamp", "Read one shloka")), {}, {})
    }

    // CI verifies on Linux; its text anti-aliasing differs slightly from other systems.
    private val options =
        RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = CHANGE_THRESHOLD))

    private fun shot(name: String, dark: Boolean = false, content: @Composable () -> Unit) =
        captureRoboImage("screenshots/$name.png", roborazziOptions = options) {
            PranaTheme(darkTheme = dark) { content() }
        }
}

private const val CHANGE_THRESHOLD = 0.001f
