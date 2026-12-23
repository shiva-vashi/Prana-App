package com.shivavashi.prana.feature.silence

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.Hint
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.designsystem.formatDay
import com.shivavashi.prana.domain.usecase.SilenceMetric
import com.shivavashi.prana.domain.usecase.SilencePoint
import com.shivavashi.prana.feature.silence.generated.resources.Res
import com.shivavashi.prana.feature.silence.generated.resources.silence_bar
import com.shivavashi.prana.feature.silence.generated.resources.silence_bar_hint
import com.shivavashi.prana.feature.silence.generated.resources.silence_bar_none
import com.shivavashi.prana.feature.silence.generated.resources.silence_chart_attempts
import com.shivavashi.prana.feature.silence.generated.resources.silence_chart_minutes
import com.shivavashi.prana.feature.silence.generated.resources.silence_chart_thoughts
import com.shivavashi.prana.feature.silence.generated.resources.silence_no_sessions_in_range
import com.shivavashi.prana.feature.silence.generated.resources.silence_span
import com.shivavashi.prana.feature.silence.generated.resources.silence_weekly
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToLong

/** One bar for each of [points]. All of them fit the width; tapping one shows its days and value. */
@Composable
internal fun SilenceChart(points: List<SilencePoint>, metric: SilenceMetric, modifier: Modifier = Modifier) {
    var selected by remember(points) { mutableStateOf<SilencePoint?>(null) }
    val highest = points.mapNotNull { it.value }.maxOrNull()
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(
                    when (metric) {
                        SilenceMetric.THOUGHTS -> Res.string.silence_chart_thoughts
                        SilenceMetric.ATTEMPTS -> Res.string.silence_chart_attempts
                        SilenceMetric.MINUTES -> Res.string.silence_chart_minutes
                    },
                ),
                style = MaterialTheme.typography.titleMedium,
            )
            if (points.any { it.from != it.to }) Hint(stringResource(Res.string.silence_weekly))
            Text(
                when {
                    highest == null -> stringResource(Res.string.silence_no_sessions_in_range)
                    else -> selected?.let { describe(it) } ?: stringResource(Res.string.silence_bar_hint)
                },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag(SilenceTags.CHART_VALUE),
            )
            // The scale: the top line is the highest bar.
            Text(highest?.let(::formatValue).orEmpty(), style = MaterialTheme.typography.labelSmall)
            HorizontalDivider()
            Bars(points, highest ?: 0.0, selected) { selected = it }
            HorizontalDivider()
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                listOfNotNull(points.firstOrNull()?.from, points.lastOrNull()?.to).forEach {
                    Text(
                        formatDay(it),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun Bars(
    points: List<SilencePoint>,
    highest: Double,
    selected: SilencePoint?,
    onSelect: (SilencePoint) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.fillMaxWidth().height(BAR_AREA).testTag(SilenceTags.CHART)
            // On the whole row, because a single bar is too narrow for a finger.
            .pointerInput(points) {
                detectTapGestures { tap ->
                    val index = (tap.x / size.width * points.size).toInt()
                    points.getOrNull(index.coerceIn(points.indices))?.let(onSelect)
                }
            },
    ) {
        points.forEach { point ->
            val label = describe(point)
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = label },
            ) { Bar(point.value, highest, isDimmed = selected != null && selected != point) }
        }
    }
}

/** No bar where there was no sitting; a stub for zero, which is a result too. */
@Composable
private fun Bar(value: Double?, highest: Double, isDimmed: Boolean) {
    if (value == null) return
    val share = if (highest > 0) (value / highest).toFloat() else 0f
    val height: Dp = maxOf(BAR_AREA * share, STUB)
    Box(
        Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = if (isDimmed) DIMMED else 1f)),
    )
}

@Composable
private fun describe(point: SilencePoint): String {
    val days = if (point.from == point.to) {
        formatDay(point.from)
    } else {
        stringResource(Res.string.silence_span, formatDay(point.from), formatDay(point.to))
    }
    val value = point.value ?: return stringResource(Res.string.silence_bar_none, days)
    return stringResource(Res.string.silence_bar, days, formatValue(value))
}

/** One decimal, but only when it says something: 4.25 -> "4.3", 4.0 -> "4". */
internal fun formatValue(value: Double): String {
    val tenths = (value * TENTHS).roundToLong()
    val whole = formatCount(tenths / TENTHS)
    return if (tenths % TENTHS == 0L) whole else "$whole.${tenths % TENTHS}"
}

private const val TENTHS = 10
private const val DIMMED = 0.4f
private val BAR_AREA = 160.dp
private val STUB = 3.dp
