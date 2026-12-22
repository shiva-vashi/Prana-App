package com.shivavashi.prana.feature.breath

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.feature.breath.generated.resources.Res
import com.shivavashi.prana.feature.breath.generated.resources.breath_om_sign
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.seconds

/** How much of [step] of a chant is done, from 0 to 1; nothing while breathing in or resting. */
internal fun chanted(step: BreathStep, moment: BreathMoment): Float = if (moment.phase.isChant) {
    ((step.from - moment.fullness) / (step.from - step.to)).coerceIn(0f, 1f)
} else {
    0f
}

/** A, U and M as wide as they are long, filling as they are chanted. Screen readers hear the phases instead. */
@Composable
internal fun ChantBar(rhythm: BreathRhythm, moment: BreathMoment, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier.fillMaxWidth().clearAndSetSemantics { testTag = BreathTags.CHANT_BAR },
    ) {
        rhythm.steps.filter { it.phase.isChant }.forEach { step ->
            val isNow = step.phase == moment.phase
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight((step.length / 1.seconds).toFloat()),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(chanted(step, moment))
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
                Text(
                    stringResource(step.phase.label),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isNow) FontWeight.Bold else FontWeight.Normal,
                    color = with(MaterialTheme.colorScheme) { if (isNow) onSurface else onSurfaceVariant },
                )
            }
        }
    }
}

/** A faint ॐ behind the letter. It keeps its size when the phone's text is larger, to stay in the circle. */
@Composable
internal fun OmSign() {
    Text(
        stringResource(Res.string.breath_om_sign),
        fontSize = with(LocalDensity.current) { 200.dp.toSp() },
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
        modifier = Modifier.clearAndSetSemantics { testTag = BreathTags.OM_SIGN },
    )
}
