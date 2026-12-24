package com.shivavashi.prana.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import com.shivavashi.prana.designsystem.theme.PranaTheme
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The icons as they are drawn, and what a screen reader says for a control with one. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class PranaIconsTest {

    private val directional = listOf(PranaIcons.Back, PranaIcons.ChevronRight)
    private val others = listOf(
        PranaIcons.ArrowUp,
        PranaIcons.ArrowDown,
        PranaIcons.ChevronDown,
        PranaIcons.Bars,
        PranaIcons.More,
        PranaIcons.Add,
        PranaIcons.Remove,
        PranaIcons.Delete,
        PranaIcons.Close,
        PranaIcons.Sort,
        PranaIcons.Reset,
        PranaIcons.EyesClosed,
        PranaIcons.Settings,
    )

    @Test
    fun everyIcon_isDrawnInTheContentColour_andNoTwoAreAlike() = runComposeUiTest {
        val icons = directional + others
        setContent {
            CompositionLocalProvider(LocalContentColor provides Color.Red) { Column { icons.forEach { Show(it) } } }
        }

        val drawn = icons.associate { it.name to pixels(it.name) }

        drawn.forEach { (name, pixels) ->
            assertTrue(pixels.flatten().any { it == Color.Red }, "$name isn't drawn in the content colour")
            assertTrue(pixels.flatten().none { it.alpha == 1f && it.green < 0.1f && it.red < 0.9f }, "$name has black")
        }
        assertEquals(icons.size, drawn.values.toSet().size)
    }

    @Test
    fun onlyIconsThatPointBackOrForward_turnAroundFromRightToLeft() = runComposeUiTest {
        setContent {
            Row {
                Column { (directional + others).forEach { Show(it) } }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column { (directional + others).forEach { Show(it, "rtl_${it.name}") } }
                }
            }
        }

        directional.forEach { assertNotEquals(pixels(it.name), pixels("rtl_${it.name}"), it.name) }
        others.forEach { assertEquals(pixels(it.name), pixels("rtl_${it.name}"), it.name) }
    }

    @Test
    fun anIcon_isFaintOnAButtonThatIsOff() = runComposeUiTest {
        setContent {
            PranaTheme {
                Column {
                    listOf(true, false).forEach {
                        IconButton(onClick = {}, Modifier.testTag("$it"), enabled = it) {
                            Icon(PranaIcons.ArrowUp, contentDescription = null)
                        }
                    }
                }
            }
        }
        assertNotEquals(pixels("true"), pixels("false"))
    }

    @Test
    fun aButtonWithAnIcon_isReadOutOnce_withoutACharacter() = runComposeUiTest {
        setContent { PranaTheme { BackButton(onClick = {}) } }

        val nodes = onAllNodesWithContentDescription("Back", useUnmergedTree = true).fetchSemanticsNodes()

        assertEquals(1, nodes.size)
        assertNull(nodes.single().config.getOrNull(SemanticsProperties.Text))
        assertTrue(nodes.single().children.isEmpty())
    }

    @Composable
    private fun Show(icon: ImageVector, tag: String = icon.name) =
        Icon(icon, contentDescription = null, Modifier.testTag(tag))

    private fun ComposeUiTest.pixels(tag: String): List<List<Color>> = onNodeWithTag(tag).captureToImage().rows()

    private fun ImageBitmap.rows(): List<List<Color>> {
        val map = toPixelMap()
        return List(height) { y -> List(width) { x -> map[x, y] } }
    }
}
