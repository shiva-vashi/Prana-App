package com.shivavashi.prana.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/** Putting a list in order, by dragging and with the actions of screen readers, and taking rows away. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OrderListTest {

    private var order by mutableStateOf(listOf("a", "b", "c", "d"))
    private val moves = mutableListOf<Pair<String, Int>>()

    /** In a page that scrolls, as in the app. */
    private fun ComposeUiTest.show(isSaved: Boolean = true) = setContent {
        Column(Modifier.height(120.dp).verticalScroll(rememberScrollState())) {
            OrderList(
                order.map { OrderItem(it, PageIcons.Japa, "Name $it") },
                onMove = { id, to ->
                    moves += id to to
                    if (isSaved) order = order.withMoved(id, to)
                },
                onRemove = { order -= it },
            )
        }
    }

    /** Down for a positive number of [rows]. */
    private fun ComposeUiTest.drag(id: String, rows: Float) {
        onNodeWithTag(OrderListTags.HANDLE_PREFIX + id).performTouchInput {
            down(center)
            val slop = if (rows > 0) viewConfiguration.touchSlop else -viewConfiguration.touchSlop
            moveBy(center.copy(x = 0f, y = slop))
            repeat(10) { moveBy(center.copy(x = 0f, y = rows * height / 10)) }
            up()
        }
        waitForIdle()
    }

    /** The names from top to bottom, as they are on the screen. */
    private fun ComposeUiTest.shown() = order.sortedBy { onNodeWithText("Name $it").getUnclippedBoundsInRoot().top }

    @Test
    fun dragging_movesARowDownAndUp() = runComposeUiTest {
        show()
        drag("a", rows = 2f)
        assertEquals(listOf("b", "c", "a", "d"), order)
        assertEquals(order, shown())
        drag("c", rows = -1f)
        assertEquals(listOf("c", "b", "a", "d"), order)
        assertEquals(listOf("a" to 2, "c" to 0), moves)
    }

    @Test
    fun draggingPastTheEnds_stopsThere_andLessThanHalfARowChangesNothing() = runComposeUiTest {
        show()
        drag("a", rows = 0.3f)
        assertEquals(emptyList(), moves)
        drag("b", rows = 9f)
        assertEquals(listOf("a", "c", "d", "b"), order)
    }

    @Test
    fun aMoveThatIsNotSaved_goesBack() = runComposeUiTest {
        show(isSaved = false)
        drag("a", rows = 1f)
        assertEquals(listOf("a" to 1), moves)
        mainClock.advanceTimeBy(2_000)
        assertEquals(listOf("a", "b", "c", "d"), shown())
    }

    @Test
    fun screenReaders_moveARowByOne_andNotPastTheEnds() = runComposeUiTest {
        show()
        fun actions(id: String) =
            onNodeWithTag(OrderListTags.ROW_PREFIX + id).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(listOf("Move Name a down"), actions("a").map { it.label })
        assertEquals(listOf("Move Name b up", "Move Name b down"), actions("b").map { it.label })
        assertEquals(listOf("Move Name d up"), actions("d").map { it.label })
        runOnIdle { actions("a").single().action() }
        assertEquals(listOf("b", "a", "c", "d"), order)
    }

    @Test
    fun eachRow_isTicked_andATapTakesItAway() = runComposeUiTest {
        show()
        onNodeWithTag(OrderListTags.ROW_PREFIX + "b").assertIsOn().assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(listOf("a", "c", "d"), order)
        assertEquals(emptyList(), moves)
        onNodeWithTag(OrderListTags.ROW_PREFIX + "b").assertDoesNotExist()
    }
}
