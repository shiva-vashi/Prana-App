package com.shivavashi.prana.feature.silence

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.Hint
import com.shivavashi.prana.designsystem.formatClock
import com.shivavashi.prana.feature.silence.generated.resources.Res
import com.shivavashi.prana.feature.silence.generated.resources.silence_beads
import com.shivavashi.prana.feature.silence.generated.resources.silence_beads_hint
import com.shivavashi.prana.model.SilenceSession
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.time.Duration.Companion.seconds

/**
 * The sitting as a mala, clockwise from the top: the beads glow where thoughts were tapped, more so
 * where several came. Shows nothing for a sitting without taps.
 */
@Composable
internal fun ThoughtBeads(session: SilenceSession, modifier: Modifier = Modifier) {
    if (session.taps.isEmpty()) return
    val beads = remember(session) { session.tapsPerBead() }
    val times = session.taps.joinToString { formatClock(it.seconds) }
    val description = stringResource(Res.string.silence_beads, times)
    val quiet = MaterialTheme.colorScheme.outlineVariant
    val lit = MaterialTheme.colorScheme.primary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .widthIn(max = RingSize)
                .aspectRatio(1f)
                .semantics { contentDescription = description }
                .testTag(SilenceTags.BEADS),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val bead = size.minDimension * BEAD_SHARE
                val ring = size.minDimension / 2 - bead * GLOW
                beads.forEachIndexed { index, taps ->
                    // The middle of the bead's share of the circle.
                    val angle = 2 * PI * (index + HALF) / beads.size - PI / 2
                    val at = center + Offset((ring * cos(angle)).toFloat(), (ring * sin(angle)).toFloat())
                    if (taps == 0) {
                        drawCircle(quiet, bead, at)
                    } else {
                        val glow = min(taps, MOST_GLOW).toFloat() / MOST_GLOW
                        drawCircle(lit.copy(alpha = GLOW_ALPHA * glow), bead * GLOW, at)
                        drawCircle(lit, bead * LIT, at)
                    }
                }
            }
            Text(formatClock((session.actualSeconds ?: session.plannedSeconds).seconds))
        }
        Hint(stringResource(Res.string.silence_beads_hint))
    }
}

private val RingSize = 240.dp

/** A bead's radius as a share of the ring's width: small enough that 108 don't touch. */
private const val BEAD_SHARE = 0.0095f
private const val HALF = 0.5

/** How much larger than a quiet bead a lit one and its glow are. */
private const val LIT = 1.7f
private const val GLOW = 4f

/** This many thoughts in one bead glow the most. */
private const val MOST_GLOW = 3
private const val GLOW_ALPHA = 0.6f
