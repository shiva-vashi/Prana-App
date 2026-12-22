package com.shivavashi.prana.feature.lotus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.shivavashi.prana.designsystem.device.rememberReduceMotion
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.domain.usecase.Lotus
import com.shivavashi.prana.feature.lotus.generated.resources.Res
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_title
import com.shivavashi.prana.feature.lotus.generated.resources.pond_cleared
import com.shivavashi.prana.feature.lotus.generated.resources.pond_description
import com.shivavashi.prana.feature.lotus.generated.resources.pond_growing
import com.shivavashi.prana.feature.lotus.generated.resources.pond_hint
import com.shivavashi.prana.feature.lotus.generated.resources.pond_next
import com.shivavashi.prana.feature.lotus.generated.resources.pond_not_drawn
import com.shivavashi.prana.feature.lotus.generated.resources.pond_section_description
import com.shivavashi.prana.feature.lotus.generated.resources.pond_total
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

/** The pond: all of it, or closer after a pinch or a tap. [open] is a section to show first, picked elsewhere. */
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
                Text(stringResource(Res.string.summary_title))
            }
        },
    ) { padding ->
        val lotus = state.lotus ?: return@LotusPage
        val view = rememberPondView()
        LaunchedEffect(open, view.size) {
            if (open != null && view.size != Size.Zero) {
                view.show(open)
                onOpened()
            }
        }
        Column(Modifier.fillMaxSize().padding(padding)) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                GrowingPond(lotus, view, onSeen = { onIntent(LotusIntent.Seen(it)) })
                ZoomButtons(view, Modifier.align(Alignment.BottomEnd).padding(8.dp))
            }
            SectionRow(lotus.growth, view)
            Details(lotus.growth, view.section)
        }
    }
}

/** Where the user is looking. */
@Stable
internal class PondView(private val scope: CoroutineScope, private val isStill: Boolean, camera: PondCamera) {
    var camera by mutableStateOf(camera)
        private set

    /** The section that was tapped; null for the whole pond. */
    var section by mutableStateOf<PondSection?>(null)

    var size by mutableStateOf(Size.Zero)
    private var glide: Job? = null

    fun move(centroid: Offset, pan: Offset, spread: Float) {
        glide?.cancel()
        camera = camera.moved(centroid, pan, spread, size)
    }

    fun zoom(by: Float) = glideTo(camera.zoomed(by, size))

    /** Null shows the whole pond. */
    fun show(target: PondSection?) {
        section = target
        if (size != Size.Zero) glideTo(if (target == null) PondCamera() else PondCamera.on(target, size))
    }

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
            save = { listOf(it.camera.zoom, it.camera.center.x, it.camera.center.y, it.section?.ordinal ?: -1) },
            restore = { saved ->
                val (zoom, x, y) = saved.map { it.toFloat() }
                PondView(scope, isStill, PondCamera(zoom, Offset(x, y))).apply {
                    section = PondSection.entries.getOrNull(saved.last().toInt())
                }
            },
        ),
    ) { PondView(scope, isStill, PondCamera()) }
}

/** Draws the pond, first growing it from what it showed last time. A tap ends that early. */
@Composable
private fun GrowingPond(lotus: Lotus, view: PondView, onSeen: (Long) -> Unit) {
    val growth = lotus.growth
    // Kept while this total is shown, because `seen` changes as soon as it has been.
    val from = remember(growth.japa) { LotusGrowth(lotus.seen ?: growth.japa) }
    val isStill = rememberReduceMotion() || from.japa >= growth.japa
    val cleared = remember(from, growth) { clearedBetween(from, growth) }
    val time = remember(growth.japa) { Animatable(if (isStill) 1f else 0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(growth.japa) {
        if (!isStill) time.animateTo(1f, tween(if (cleared == null) GROW_MS else CLEAR_MS, easing = LinearEasing))
    }
    // Also after a tap that skipped the rest, but not when the user left half-way.
    val isDone by remember(time) { derivedStateOf { time.value >= 1f } }
    LaunchedEffect(growth.japa, isDone) { if (isDone && lotus.seen != growth.japa) onSeen(growth.japa) }

    val pictures = remember { PondSection.entries.associateWith { LotusPictures(it.look) } }
    val colors = pondColors(isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val description = stringResource(
        Res.string.pond_description,
        formatCount(growth.flowers(PondSection.RED)),
        formatCount(growth.flowers(PondSection.YELLOW)),
        formatCount(growth.flowers(PondSection.BLUE)),
        formatCount(growth.flowers(PondSection.VIOLET)),
        formatCount(growth.diyas),
    )
    val onTap: (Offset) -> Unit by rememberUpdatedState { point ->
        if (time.isRunning) {
            scope.launch { time.snapTo(1f) }
        } else {
            sectionAt(view.camera.toPond(point, view.size))?.let(view::show)
        }
    }
    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .clipToBounds()
                .onSizeChanged { view.size = it.toSize() }
                .pointerInput(view) {
                    detectTransformGestures { centroid, pan, spread, _ -> view.move(centroid, pan, spread) }
                }
                .pointerInput(view) { detectTapGestures { onTap(it) } }
                .testTag(LotusTags.POND)
                .semantics {
                    contentDescription = description
                    role = Role.Image
                },
        ) { drawPond(pondFrame(from, growth, time.value), growth.diyas, pictures, colors, view.camera) }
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

@Composable
private fun ZoomButtons(view: PondView, modifier: Modifier) {
    Column(modifier) {
        ZoomButton("+", stringResource(Res.string.pond_zoom_in)) { view.zoom(ZOOM_STEP) }
        ZoomButton("−", stringResource(Res.string.pond_zoom_out)) { view.zoom(1 / ZOOM_STEP) }
        ZoomButton("⤢", stringResource(Res.string.pond_whole)) { view.show(null) }
    }
}

@Composable
private fun ZoomButton(sign: String, label: String, onClick: () -> Unit) {
    FilledTonalIconButton(onClick, Modifier.semantics { contentDescription = label }) {
        Text(sign, style = MaterialTheme.typography.titleLarge, modifier = Modifier.clearAndSetSemantics {})
    }
}

/** The four sections with their flowers in numbers. They are the way into a section for a screen reader too. */
@Composable
private fun SectionRow(growth: LotusGrowth, view: PondView) {
    Row(Modifier.fillMaxWidth().padding(8.dp), Arrangement.spacedBy(4.dp)) {
        PondSection.entries.forEach { section ->
            val isChosen = view.section == section
            val name = stringResource(section.texts.name)
            val flowers = formatCount(growth.flowers(section))
            val description = stringResource(Res.string.pond_section_description, name, flowers)
            val theme = MaterialTheme.colorScheme
            Surface(
                color = if (isChosen) theme.secondaryContainer else theme.surface,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .selectable(isChosen, role = Role.Tab) { view.show(if (isChosen) null else section) }
                        .testTag(LotusTags.section(section))
                        .semantics { contentDescription = description }
                        .padding(vertical = 6.dp),
                ) {
                    FlowerIcon(section, Modifier.size(32.dp))
                    Text(
                        flowers,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                    Text(
                        name,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
            }
        }
    }
}

/** [section]'s full flower. */
@Composable
internal fun FlowerIcon(section: PondSection, modifier: Modifier) {
    Canvas(modifier) {
        drawLotus(section.look, center + Offset(0f, size.height * 0.08f), size.minDimension / 2, 1f)
    }
}

/** In words: the chosen section, or the pond's total. As high for both, so that the pond keeps its size. */
@Composable
private fun Details(growth: LotusGrowth, section: PondSection?) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp).padding(horizontal = 16.dp).padding(bottom = 8.dp),
    ) {
        if (section == null) {
            val left = PondSection.RED.japaPerFlower - growth.japaTowardsNext(PondSection.RED)
            Text(
                stringResource(Res.string.pond_total, formatCount(growth.japa.coerceAtLeast(0))),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(stringResource(Res.string.pond_next, formatCount(left)))
            Quiet(stringResource(Res.string.pond_hint))
        } else {
            Text(stringResource(section.texts.title), style = MaterialTheme.typography.titleMedium)
            Quiet(stringResource(section.texts.meaning))
            Text(
                stringResource(
                    Res.string.pond_growing,
                    formatCount(growth.japaTowardsNext(section)),
                    formatCount(section.japaPerFlower),
                ),
            )
            val notDrawn = growth.flowers(section) - growth.drawn(section)
            if (notDrawn > 0) Quiet(stringResource(Res.string.pond_not_drawn, formatCount(notDrawn)))
        }
    }
}

@Composable
internal fun Quiet(text: String, modifier: Modifier = Modifier) = Text(
    text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = modifier,
)

private const val ZOOM_STEP = 1.6f
private const val GLIDE_MS = 450
private const val GROW_MS = 1_800
private const val CLEAR_MS = 4_500

/** How long the message about a cleared section stays after the animation, so that it doesn't hide the pond. */
private const val MESSAGE_MS = 5_000L
