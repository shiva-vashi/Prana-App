package com.shivavashi.prana.designsystem

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.shivavashi.prana.designsystem.generated.resources.Res
import com.shivavashi.prana.designsystem.generated.resources.order_down
import com.shivavashi.prana.designsystem.generated.resources.order_up
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

/** One row of an [OrderList]. */
data class OrderItem(val id: String, val icon: ImageVector, val name: String)

/** Stable tags for UI tests, each followed by the item's id. */
object OrderListTags {
    const val ROW_PREFIX = "order_row_"
    const val HANDLE_PREFIX = "order_handle_"
}

/** How long a dropped row waits in its new place for the new order, before it goes back. */
private val SAVE_WAIT = 500.milliseconds

/**
 * A short list in a card of what is chosen, to put in order by dragging a row's handle. Each row is ticked, and a tap
 * takes it away. [onMove] gets an id and its new index, and [onRemove] an id; the caller then gives the new [items].
 * It doesn't scroll, but can be in a page that does.
 */
@Composable
fun OrderList(
    items: List<OrderItem>,
    onMove: (id: String, to: Int) -> Unit,
    onRemove: (id: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val state = remember(scope) { OrderListState(scope) }
    state.ids = items.map { it.id }
    val move by rememberUpdatedState(onMove)
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.onSizeChanged { state.height = it.height }) {
            items.forEachIndexed { index, item ->
                key(item.id) {
                    val isDragged = state.draggedId == item.id
                    val slot by animateFloatAsState(state.slotOf(index).toFloat())
                    OrderRow(
                        item,
                        isFirst = index == 0,
                        isLast = index == items.lastIndex,
                        onMove = { by -> onMove(item.id, index + by) },
                        onRemove = { onRemove(item.id) },
                        handle = Modifier.pointerInput(state) {
                            detectVerticalDragGestures(
                                onDragStart = { state.start(item.id) },
                                onDragEnd = { state.drop { id, to -> move(id, to) } },
                                onDragCancel = state::cancel,
                            ) { change, amount ->
                                change.consume()
                                state.dragBy(amount)
                            }
                        },
                        modifier = Modifier
                            .zIndex(if (isDragged) 1f else 0f)
                            .graphicsLayer {
                                val shown = if (isDragged) state.position else slot
                                translationY = (shown - index) * state.rowHeight
                                shadowElevation = if (isDragged) 4.dp.toPx() else 0f
                            }
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    )
                }
            }
        }
    }
}

/** This list with [item] at index [to], or as it is when that can't be. */
fun <T> List<T>.withMoved(item: T, to: Int): List<T> =
    if (item !in this || to !in indices) this else (this - item).toMutableList().apply { add(to, item) }

/** The drag, counted in rows, so that a row keeps its place on the screen when the new order arrives. */
@Stable
private class OrderListState(private val scope: CoroutineScope) {
    var ids by mutableStateOf(emptyList<String>())
    var height by mutableStateOf(0)
    var draggedId by mutableStateOf<String?>(null)
        private set
    var position by mutableFloatStateOf(0f)
        private set

    /** Counts the drags, so that the end of one doesn't stop the next. */
    private var drags = 0

    val rowHeight: Float get() = if (ids.isEmpty()) 0f else height.toFloat() / ids.size

    private val target: Int get() = position.roundToInt()

    /** Where the row at [index] is shown while another one is dragged over it. */
    fun slotOf(index: Int): Int {
        val from = ids.indexOf(draggedId)
        return when {
            from < 0 -> index
            index == from -> target
            index in (from + 1)..target -> index - 1
            index in target..<from -> index + 1
            else -> index
        }
    }

    fun start(id: String) {
        drags++
        draggedId = id
        position = ids.indexOf(id).toFloat()
    }

    fun dragBy(pixels: Float) {
        if (rowHeight > 0f) position = (position + pixels / rowHeight).coerceIn(0f, ids.lastIndex.toFloat())
    }

    fun cancel() {
        draggedId = null
    }

    /** Lets the row slide into its place, and holds it there until the new order has been saved. */
    fun drop(onMove: (id: String, to: Int) -> Unit) {
        val id = draggedId ?: return
        val to = target
        val drag = drags
        if (ids.indexOf(id) != to) onMove(id, to)
        scope.launch {
            animate(position, to.toFloat()) { value, _ -> if (drag == drags) position = value }
            withTimeoutOrNull(SAVE_WAIT) { snapshotFlow { ids.indexOf(id) }.first { it == to } }
            if (drag == drags) cancel()
        }
    }
}

/** The handle, and the rest of the row, which is the checkbox. Screen readers move it with its actions instead. */
@Composable
private fun OrderRow(
    item: OrderItem,
    isFirst: Boolean,
    isLast: Boolean,
    onMove: (by: Int) -> Unit,
    onRemove: () -> Unit,
    handle: Modifier,
    modifier: Modifier,
) {
    val line = MaterialTheme.colorScheme.outlineVariant
    val up = moveAction(stringResource(Res.string.order_up, item.name)) { onMove(-1) }
    val down = moveAction(stringResource(Res.string.order_down, item.name)) { onMove(1) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                if (isLast) return@drawBehind
                val y = size.height - 1.dp.toPx() / 2
                drawLine(line, Offset(16.dp.toPx(), y), Offset(size.width, y), 1.dp.toPx())
            },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = handle.size(48.dp).clearAndSetSemantics { testTag = OrderListTags.HANDLE_PREFIX + item.id },
        ) { Icon(PranaIcons.Bars, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .toggleable(value = true, role = Role.Checkbox, onValueChange = { onRemove() })
                .semantics { customActions = listOfNotNull(up.takeUnless { isFirst }, down.takeUnless { isLast }) }
                .testTag(OrderListTags.ROW_PREFIX + item.id)
                .heightIn(min = 48.dp)
                .padding(end = 16.dp),
        ) {
            PageIcon(item.icon)
            Text(item.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            RoundCheck(isChecked = true)
        }
    }
}

private fun moveAction(label: String, move: () -> Unit) = CustomAccessibilityAction(label) {
    move()
    true
}
