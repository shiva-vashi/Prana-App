package com.shivavashi.prana.feature.counter.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.feature.counter.common.SystemBackHandler
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.counter_add_one
import com.shivavashi.prana.feature.counter.generated.resources.counter_undo_one
import com.shivavashi.prana.feature.counter.generated.resources.eyes_closed_done
import com.shivavashi.prana.feature.counter.generated.resources.eyes_closed_hint
import com.shivavashi.prana.feature.counter.generated.resources.eyes_closed_leave
import com.shivavashi.prana.feature.counter.generated.resources.eyes_closed_left
import com.shivavashi.prana.model.Count
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/**
 * Counting without looking: a near-black screen where a tap anywhere adds one,
 * a swipe left undoes one, and press and hold (or system back) leaves. Screen
 * readers handle touches themselves, so they get the same three as actions.
 */
@Composable
internal fun EyesClosedCounter(
    count: Count,
    countDown: Boolean,
    onAdd: () -> Unit,
    onUndo: () -> Unit,
    onLeave: () -> Unit,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val addLabel = stringResource(Res.string.counter_add_one)
    val undoLabel = stringResource(Res.string.counter_undo_one)
    val leaveLabel = stringResource(Res.string.eyes_closed_leave)
    val description = if (countDown) {
        stringResource(Res.string.eyes_closed_left, (count.remaining ?: count.done).toString())
    } else {
        stringResource(Res.string.eyes_closed_done, count.done.toString())
    }
    val currentAdd by rememberUpdatedState(onAdd)
    val currentUndo by rememberUpdatedState(onUndo)
    val currentLeave by rememberUpdatedState(onLeave)
    SystemBackHandler { currentLeave() }

    Box(modifier.fillMaxSize().background(EyesClosedBackground)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectEyesClosedGestures(
                        onTap = { currentAdd() },
                        onSwipeLeft = { currentUndo() },
                        onHold = { currentLeave() },
                    )
                }
                .semantics {
                    contentDescription = description
                    liveRegion = LiveRegionMode.Polite
                    role = Role.Button
                    onClick(addLabel) {
                        currentAdd()
                        true
                    }
                    onLongClick(leaveLabel) {
                        currentLeave()
                        true
                    }
                    customActions = listOf(
                        CustomAccessibilityAction(undoLabel) {
                            currentUndo()
                            true
                        },
                        CustomAccessibilityAction(leaveLabel) {
                            currentLeave()
                            true
                        },
                    )
                }
                .testTag(TestTags.EYES_CLOSED),
        ) { GestureHint() }
        // A count that couldn't be saved must still be noticed.
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).safeDrawingPadding())
    }
}

/** What the gestures do, shown dimly on entry and then gone. Screen readers skip it: they have the actions. */
@Composable
private fun GestureHint() {
    var isVisible by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(HINT_MS)
        isVisible = false
    }
    AnimatedVisibility(isVisible, exit = fadeOut(tween(HINT_FADE_MS))) {
        Text(
            stringResource(Res.string.eyes_closed_hint),
            style = MaterialTheme.typography.titleMedium.let { it.copy(lineHeight = it.lineHeight * HINT_SPACING) },
            color = EyesClosedHint,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .safeDrawingPadding()
                .padding(32.dp)
                .clearAndSetSemantics { testTag = TestTags.EYES_CLOSED_HINT },
        )
    }
}

/**
 * One gesture per touch, told apart when the finger lifts. A finger that stays
 * put for [HOLD_MS] is a hold; one that moves too far for a tap, but not left
 * far enough for a swipe, does nothing rather than guess.
 */
private suspend fun PointerInputScope.detectEyesClosedGestures(
    onTap: () -> Unit,
    onSwipeLeft: () -> Unit,
    onHold: () -> Unit,
) {
    val tapRange = TapRange.toPx()
    val swipeRange = SwipeRange.toPx()
    awaitEachGesture {
        val down = awaitFirstDown()
        val still = try {
            withTimeout(HOLD_MS) { awaitMove(down.id, down.position) { it.getDistance() > tapRange } }
        } catch (_: PointerEventTimeoutCancellationException) {
            onHold()
            return@awaitEachGesture
        }
        val moved = if (still is Movement.Moving) awaitMove(down.id, down.position) { false } else still
        val by = (moved as? Movement.Lifted)?.by ?: return@awaitEachGesture
        when {
            by.getDistance() <= tapRange -> onTap()
            -by.x >= swipeRange && abs(by.x) > abs(by.y) -> onSwipeLeft()
        }
    }
}

private sealed interface Movement {
    data object Moving : Movement

    /** The system took the touch over, e.g. for its own back or home gesture. */
    data object Cancelled : Movement
    data class Lifted(val by: Offset) : Movement
}

/** Follows a finger until it lifts, its touch is taken over, or [isFar] says it has moved far enough. */
private suspend fun AwaitPointerEventScope.awaitMove(
    id: PointerId,
    start: Offset,
    isFar: (Offset) -> Boolean,
): Movement {
    var movement: Movement? = null
    while (movement == null) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == id }
        movement = when {
            change == null || change.isConsumed -> Movement.Cancelled
            !change.pressed -> Movement.Lifted(change.position - start)
            isFar(change.position - start) -> Movement.Moving
            else -> null
        }
    }
    return movement
}

private val EyesClosedBackground = Color(0xFF050505)
private val EyesClosedHint = Color(0xFF7A7A7A)
private const val HINT_MS = 5_000L
private const val HINT_FADE_MS = 1_000
private const val HINT_SPACING = 1.5f

/** Longer than a usual long press, so a slow, relaxed tap doesn't leave by accident. */
private const val HOLD_MS = 800L
private val TapRange: Dp = 24.dp
private val SwipeRange: Dp = 64.dp
