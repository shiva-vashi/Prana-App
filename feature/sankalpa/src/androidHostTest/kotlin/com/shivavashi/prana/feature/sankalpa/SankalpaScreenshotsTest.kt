package com.shivavashi.prana.feature.sankalpa

import androidx.compose.runtime.Composable
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.domain.usecase.VowDays
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.time.Instant

/** Visual baselines of the sankalpa pages. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel5)
class SankalpaScreenshotsTest {

    private val start = LocalDate(2026, 12, 1)
    private val today = LocalDate(2026, 12, 12)
    private val count = Count(1, "Gayatri", done = 1_000, goal = null, startedAt = Instant.fromEpochMilliseconds(0))
    private val vow = Vow(1, 1, "Gayatri", "For my family's health", 108, 40, start, restartOnMiss = false)

    /** Day 12: day 5 was missed, and today has 54. */
    private val amounts = (0..11).associate {
        start.plus(it, DateTimeUnit.DAY) to if (it == 4) {
            0
        } else if (it == 11) {
            54
        } else {
            108
        }
    }
    private val completed = vow.copy(
        id = 2,
        status = VowStatus.COMPLETED,
        closedDay = LocalDate(2027, 1, 9),
        keptDays = 39,
        missedDays = 1,
    )

    private fun active(vow: Vow = this.vow, count: Count? = this.count) =
        VowDays(vow, count, amounts).let { ActiveVow(it, it.progress(today)) }

    @Test
    fun list() = shot("sankalpa_list") {
        SankalpaScreen(
            SankalpaState(listOf(active()), listOf(VowDays(completed, count, emptyMap())), isLoading = false),
            {},
            {},
            {},
            {},
            {},
        )
    }

    @Test
    fun form() = shot("sankalpa_new", dark = true) {
        NewVowScreen(NewVowState(counts = listOf(count), countId = 1, isLoading = false), {}, {})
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
