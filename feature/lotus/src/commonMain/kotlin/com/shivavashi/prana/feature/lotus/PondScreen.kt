package com.shivavashi.prana.feature.lotus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.shivavashi.prana.designsystem.device.rememberReduceMotion
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.domain.usecase.Lotus
import com.shivavashi.prana.feature.lotus.generated.resources.Res
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_title
import com.shivavashi.prana.feature.lotus.generated.resources.pond_all
import com.shivavashi.prana.feature.lotus.generated.resources.pond_cleared
import com.shivavashi.prana.feature.lotus.generated.resources.pond_description
import com.shivavashi.prana.feature.lotus.generated.resources.pond_whole
import com.shivavashi.prana.feature.lotus.generated.resources.pond_zoom_in
import com.shivavashi.prana.feature.lotus.generated.resources.pond_zoom_out
import com.shivavashi.prana.feature.lotus.generated.resources.summary_title
import com.shivavashi.prana.model.LotusGrowth
import com.shivavashi.prana.model.PondSection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** The pond with all of its flowers, or only one colour. [open] is a colour to show first, picked elsewhere. */
@Composable
fun PondScreen(
    state: LotusState,
    onIntent: (LotusIntent) -> Unit,
    onSummary: () -> Unit,
    onBack: () -> Unit,
    open: PondSection? = null,
    onOpened: () -> Unit = {},
) {
    LotusPage(
        title = stringResource(Res.string.lotus_title),
        hasError = state.hasError,
        onIntent = onIntent,
        onBack = onBack,
        actions = {
            TextButton(onClick = onSummary, modifier = Modifier.testTag(LotusTags.SUMMARY)) {
                Text(stringResource(Res.string.summary_title), color = linkColor())
            }
        },
    ) { padding ->
        val lotus = state.lotus ?: return@LotusPage
        val view = rememberPondView()
        LaunchedEffect(open) {
            if (open != null) {
                view.only = open
                onOpened()
            }
        }
        val pond: @Composable (Modifier) -> Unit = { modifier ->
            Box(modifier) {
                GrowingPond(lotus, view, onSeen = { onIntent(LotusIntent.Seen(it)) })
                WayBack(view, Modifier.align(Alignment.BottomEnd).padding(12.dp))
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            // Side by side when wide: below the pond, the words would leave it only a strip.
            if (maxWidth > maxHeight) {
                Row(Modifier.fillMaxSize()) {
                    pond(Modifier.weight(1f).fillMaxHeight())
                    Column(Modifier.width(PANEL_WIDTH).fillMaxHeight().verticalScroll(rememberScrollState())) {
                        SectionRow(lotus.growth, view)
                        Details(lotus.growth, view.only)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    pond(Modifier.weight(1f).fillMaxWidth())
                    SectionRow(lotus.growth, view)
                    Details(lotus.growth, view.only)
                }
            }
        }
    }
}

/** Where the user is looking, and at which flowers. */
@Stable
internal class PondView(private val scope: CoroutineScope, private val isStill: Boolean, camera: PondCamera) {
    var camera by mutableStateOf(camera)
        private set

    /** The one colour whose flowers are shown; null for all. */
    var only by mutableStateOf<PondSection?>(null)

    /** Whether there is more of the pond than what is in view. */
    val isClose by derivedStateOf { this.camera.zoom > 1f }

    var size by mutableStateOf(Size.Zero)
    private var glide: Job? = null

    fun move(centroid: Offset, pan: Offset, spread: Float) {
        glide?.cancel()
        camera = camera.moved(centroid, pan, spread, size)
    }

    fun zoom(by: Float) = glideTo(camera.zoomed(by, size))

    fun doubleTap(point: Offset) = glideTo(camera.doubleTapped(point, size))

    fun showAll() = glideTo(PondCamera())

    private fun glideTo(goal: PondCamera) {
        glide?.cancel()
        if (isStill) {
            camera = goal
            return
        }
        val start = camera
        glide = scope.launch {
            animate(0f, 1f, animationSpec = tween(GLIDE_MS, easing = FastOutSlowInEasing)) { share, _ ->
                camera = start.towards(goal, share)
            }
        }
    }
}

@Composable
private fun rememberPondView(): PondView {
    val scope = rememberCoroutineScope()
    val isStill = rememberReduceMotion()
    return rememberSaveable(
        saver = listSaver(
            save = { listOf(it.camera.zoom, it.camera.center.x, it.camera.center.y, it.only?.ordinal ?: -1) },
            restore = { saved ->
                val (zoom, x, y) = saved.map { it.toFloat() }
                PondView(scope, isStill, PondCamera(zoom, Offset(x, y))).apply {
                    only = PondSection.entries.getOrNull(saved.last().toInt())
                }
            },
        ),
    ) { PondView(scope, isStill, PondCamera(PondCamera.FIRST_ZOOM)) }
}

/** Draws the pond, first growing it from what it showed last time. A tap ends that early. */
@Composable
private fun GrowingPond(lotus: Lotus, view: PondView, onSeen: (Long) -> Unit) {
    val growth = lotus.growth
    // Kept while this total is shown, because `seen` changes as soon as it has been.
    val from = remember(growth.japa) { LotusGrowth(lotus.seen ?: growth.japa) }
    val reduceMotion = rememberReduceMotion()
    val isStill = reduceMotion || from.japa >= growth.japa
    val cleared = remember(from, growth) { clearedBetween(from, growth) }
    val time = remember(growth.japa) { Animatable(if (isStill) 1f else 0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(growth.japa) {
        if (!isStill) time.animateTo(1f, tween(if (cleared == null) GROW_MS else CLEAR_MS, easing = LinearEasing))
    }
    // Also after a tap that skipped the rest, but not when the user left half-way.
    val isDone by remember(time) { derivedStateOf { time.value >= 1f } }
    LaunchedEffect(growth.japa, isDone) { if (isDone && lotus.seen != growth.japa) onSeen(growth.japa) }

    val pictures = rememberPondPictures()
    val clock = rememberPondClock(isStill = reduceMotion)
    val shown = rememberShown(view.only, isStill = reduceMotion)
    val zoomIn = stringResource(Res.string.pond_zoom_in)
    val zoomOut = stringResource(Res.string.pond_zoom_out)
    val description = stringResource(
        Res.string.pond_description,
        formatCount(growth.flowers(PondSection.RED)),
        formatCount(growth.flowers(PondSection.YELLOW)),
        formatCount(growth.flowers(PondSection.BLUE)),
        formatCount(growth.flowers(PondSection.VIOLET)),
        formatCount(growth.diyas),
    )
    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .clipToBounds()
                .onSizeChanged { view.size = it.toSize() }
                .pointerInput(view) {
                    detectTransformGestures { centroid, pan, spread, _ -> view.move(centroid, pan, spread) }
                }
                .pointerInput(view, clock, time) {
                    // The water answers at once, before it is clear whether this is a tap or a drag.
                    detectTapGestures(
                        onPress = { clock.touch(view.camera.toPond(it, view.size)) },
                        onDoubleTap = view::doubleTap,
                        onTap = { if (time.isRunning) scope.launch { time.snapTo(1f) } },
                    )
                }
                .testTag(LotusTags.POND)
                .semantics {
                    contentDescription = description
                    role = Role.Image
                    // For those who can't pinch.
                    customActions = listOf(
                        CustomAccessibilityAction(zoomIn) { view.zoom(ZOOM_STEP).let { true } },
                        CustomAccessibilityAction(zoomOut) { view.zoom(1 / ZOOM_STEP).let { true } },
                    )
                },
        ) {
            val frame = pondFrame(from, growth, time.value)
            drawPond(frame, growth.diyas, pictures, view.camera, clock) { shown[it.ordinal].value }
        }
        var isTold by remember(growth.japa) { mutableStateOf(false) }
        LaunchedEffect(growth.japa, isDone) {
            if (isDone) {
                delay(MESSAGE_MS)
                isTold = true
            }
        }
        if (cleared != null && !isTold) ClearedMessage(cleared, Modifier.align(Alignment.TopCenter))
    }
}

/** How much of each colour is shown, 0..1: all of them, or [only] one. */
@Composable
private fun rememberShown(only: PondSection?, isStill: Boolean): List<State<Float>> = PondSection.entries.map {
    animateFloatAsState(if (only == null || only == it) 1f else 0f, if (isStill) snap() else tween(FILTER_MS))
}

@Composable
private fun ClearedMessage(section: PondSection, modifier: Modifier) {
    val next = PondSection.entries[section.ordinal + 1]
    Surface(
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.padding(12.dp).semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(
            stringResource(
                Res.string.pond_cleared,
                stringResource(section.texts.name),
                stringResource(next.texts.name),
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

/** The ways back to all flowers and to all of the pond. */
@Composable
private fun WayBack(view: PondView, modifier: Modifier) {
    Row(modifier, Arrangement.spacedBy(8.dp)) {
        if (view.only != null) PondButton(stringResource(Res.string.pond_all)) { view.only = null }
        if (view.isClose) PondButton(stringResource(Res.string.pond_whole), view::showAll)
    }
}

@Composable
private fun PondButton(text: String, onClick: () -> Unit) = Button(
    onClick = onClick,
    colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = BUTTON_ALPHA),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ),
) { Text(text) }

/** Beside the pond, wide enough for the four colours. */
private val PANEL_WIDTH = 320.dp
private const val BUTTON_ALPHA = 0.92f
private const val ZOOM_STEP = 1.6f
private const val GLIDE_MS = 450
private const val FILTER_MS = 350
private const val GROW_MS = 1_800
private const val CLEAR_MS = 4_500

/** How long the message about a cleared section stays after the animation, so that it doesn't hide the pond. */
private const val MESSAGE_MS = 5_000L
