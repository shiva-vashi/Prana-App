package com.shivavashi.prana.feature.lotus

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.v2.runComposeUiTest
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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.BeforeTest
import kotlin.test.Test

/** Visual baselines of the flowers, the pond and its summary. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel5)
class LotusScreenshotsTest {

    /** With "Remove animations" the water stands still, so every picture is the same. */
    @BeforeTest
    fun removeAnimations() {
        val resolver = RuntimeEnvironment.getApplication().contentResolver
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    @Test
    fun fromBudToFlower() = shot("lotus_flowers") {
        Column(Modifier.background(Color(0xFF3E8E97))) {
            PondSection.entries.forEach { section ->
                val photos = rememberLotus(section)
                Row {
                    listOf(0f, 0.25f, 0.5f, 0.65f, 0.8f, 1f).forEach { progress ->
                        Canvas(Modifier.size(64.dp)) {
                            drawLotus(photos, center, size.width / 2, progress, pixels = size.width)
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
    fun pondInDarkTheme() = pond("pond_dark", LotusGrowth(1_234_567, diyas = 1), dark = true)

    @Test
    fun oneColour() = pond("pond_section", LotusGrowth(1_234_567), open = PondSection.YELLOW)

    /** On its side the phone shows the words beside the pond, not under it. */
    @Test
    @Config(qualifiers = "+land")
    fun pondOnItsSide() = pond("pond_landscape", LotusGrowth(1_234_567, diyas = 1))

    /** As deep as two fingers can zoom, where plants and flowers are still sharp. */
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun pondUpClose() = runComposeUiTest {
        val lotus = Lotus(LotusGrowth(1_234_567), seen = 1_234_567)
        setContent { PranaTheme { PondScreen(LotusState(lotus), {}, {}, {}) } }
        val pond = onNodeWithTag(LotusTags.POND)
        repeat(3) {
            pond.performTouchInput {
                val near = Offset(width * 0.05f, 0f)
                val far = Offset(width * 0.45f, 0f)
                pinch(center - near, center - far, center + near, center + far)
            }
        }
        pond.captureRoboImage("screenshots/pond_close.png", roborazziOptions = options)
    }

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
