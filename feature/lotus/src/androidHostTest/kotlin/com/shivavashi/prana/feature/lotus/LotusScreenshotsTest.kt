package com.shivavashi.prana.feature.lotus

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.shivavashi.prana.designsystem.theme.PranaTheme
import com.shivavashi.prana.domain.usecase.Lotus
import com.shivavashi.prana.model.LotusGrowth
import com.shivavashi.prana.model.PondSection
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

/** Visual baselines of the flowers, the pond and its summary. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel5)
class LotusScreenshotsTest {

    @Test
    fun fromBudToFlower() = shot("lotus_flowers") {
        Column(Modifier.background(Color(0xFF3E8E97))) {
            PondSection.entries.forEach { section ->
                Row {
                    listOf(0f, 0.25f, 0.5f, 0.65f, 0.8f, 1f).forEach { progress ->
                        Canvas(Modifier.size(64.dp)) {
                            drawLotus(section.look, center + Offset(0f, size.height * 0.1f), size.width / 2, progress)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun newPond() = pond("pond_new", LotusGrowth(70))

    @Test
    fun fullPond() = pond("pond_full", LotusGrowth(77 * 108_000_000L + 98_765_432, diyas = 5))

    @Test
    fun pondByMoonlight() = pond("pond_dark", LotusGrowth(1_234_567, diyas = 1), dark = true)

    @Test
    fun section() = pond("pond_section", LotusGrowth(1_234_567), open = PondSection.YELLOW)

    @Test
    fun summary() = shot("lotus_summary") {
        SummaryScreen(LotusState(Lotus(LotusGrowth(1_234_567, diyas = 2), added = 50_000)), {}, {}) {}
    }

    private fun pond(name: String, growth: LotusGrowth, dark: Boolean = false, open: PondSection? = null) =
        shot(name, dark) { PondScreen(LotusState(Lotus(growth, seen = growth.japa)), {}, {}, {}, open) }

    // CI verifies on Linux; its text anti-aliasing differs slightly from other systems.
    private val options =
        RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = CHANGE_THRESHOLD))

    private fun shot(name: String, dark: Boolean = false, content: @Composable () -> Unit) =
        captureRoboImage("screenshots/$name.png", roborazziOptions = options) {
            PranaTheme(darkTheme = dark, content = content)
        }
}

private const val CHANGE_THRESHOLD = 0.001f
