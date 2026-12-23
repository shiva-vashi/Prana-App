package com.shivavashi.prana.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** The colourful icons of the app's pages. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class PageIconsTest {

    private val tiles = listOf(
        TileIcons.Japa,
        TileIcons.Sankalpa,
        TileIcons.Breathe,
        TileIcons.Silence,
        TileIcons.Lotus,
        TileIcons.More,
    )

    @Test
    fun everyIcon_isDrawnInItsOwnColours_andNoTwoAreAlike() = runComposeUiTest {
        val icons = PageIcons.all.associateBy { it.name } + tiles.associateBy { "tile_${it.name}" }
        setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                icons.forEach { (tag, icon) -> PageIcon(icon, Modifier.testTag(tag)) }
            }
        }

        val drawn = icons.keys.associateWith { tag ->
            val map = onNodeWithTag(tag).performScrollTo().captureToImage().toPixelMap()
            List(map.width * map.height) { map[it % map.width, it / map.width] }
        }

        drawn.forEach { (tag, pixels) ->
            val coloured = pixels.count { maxOf(it.red, it.green, it.blue) - minOf(it.red, it.green, it.blue) > 0.2f }
            assertTrue(coloured > pixels.size / 10, "$tag has colour in $coloured of ${pixels.size} pixels")
        }
        assertEquals(icons.size, drawn.values.toSet().size)
    }

    /** The widget saves these names, so an icon left out of the list would be lost there. */
    @Test
    fun everyIcon_isFoundByItsName() {
        val icons = PageIcons.javaClass.methods.filter {
            it.returnType == ImageVector::class.java &&
                it.parameterCount == 0
        }
        assertEquals(PageIcons.all.size, icons.size)
        icons.forEach {
            val icon = it.invoke(PageIcons) as ImageVector
            assertEquals("get${icon.name}", it.name)
            assertSame(icon, PageIcons.named(icon.name))
        }
        assertNull(PageIcons.named("📿"))
    }
}
