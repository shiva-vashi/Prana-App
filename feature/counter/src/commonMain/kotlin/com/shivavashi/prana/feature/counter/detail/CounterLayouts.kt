@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.counter.detail

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.PranaIcons
import com.shivavashi.prana.designsystem.PrimaryButton
import com.shivavashi.prana.designsystem.ProgressBar
import com.shivavashi.prana.designsystem.device.rememberTapFeedback
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.feature.counter.common.CounterTapControls
import com.shivavashi.prana.feature.counter.common.TestTags
import com.shivavashi.prana.feature.counter.generated.resources.Res
import com.shivavashi.prana.feature.counter.generated.resources.counter_add_one
import com.shivavashi.prana.feature.counter.generated.resources.counter_count_down
import com.shivavashi.prana.feature.counter.generated.resources.counter_done_edit
import com.shivavashi.prana.feature.counter.generated.resources.counter_goal_reached
import com.shivavashi.prana.feature.counter.generated.resources.counter_goal_reached_down
import com.shivavashi.prana.feature.counter.generated.resources.counter_japa_done
import com.shivavashi.prana.feature.counter.generated.resources.counter_left_edit
import com.shivavashi.prana.feature.counter.generated.resources.counter_left_of
import com.shivavashi.prana.feature.counter.generated.resources.counter_malas
import com.shivavashi.prana.feature.counter.generated.resources.counter_needs_goal
import com.shivavashi.prana.feature.counter.generated.resources.counter_of_goal
import com.shivavashi.prana.feature.counter.generated.resources.counter_over
import com.shivavashi.prana.feature.counter.generated.resources.counter_remove_one
import com.shivavashi.prana.feature.counter.generated.resources.counter_set_goal
import com.shivavashi.prana.feature.counter.generated.resources.counter_undo_one
import com.shivavashi.prana.feature.counter.generated.resources.eyes_closed_open
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.MALA_BEADS
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Big Plus / Big Minus: a dominant pad and a small opposite button.
 * Big Plus: the pad adds one. Big Minus: the pad also records one japa, but the
 * number shown is what's left (goal − done), going negative past the goal.
 */
@Composable
internal fun BigButtonLayout(count: Count, state: CounterState, onIntent: (CounterIntent) -> Unit, minus: Boolean) {
    val feedback = rememberTapFeedback(state.sound, state.haptics)
    val undoLabel = stringResource(Res.string.counter_undo_one)
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        // Compact header: count + goal on the left, the small opposite button on the right.
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            CountHeader(
                count,
                countDown = minus,
                onEdit = { onIntent(CounterIntent.OpenDialog(CounterDialog.EditCount)) },
                compact = true,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            if (state.showsEyesClosedButton) {
                EyesClosedButton(onIntent)
                Spacer(Modifier.width(12.dp))
            }
            CounterTapControls {
                CounterButton(
                    onClick = {
                        feedback()
                        onIntent(CounterIntent.Decrement)
                    },
                    enabled = count.done > 0 && !count.isCompleted,
                    modifier = Modifier
                        .size(width = 64.dp, height = 48.dp)
                        .testTag(TestTags.SMALL_BUTTON)
                        .semantics { contentDescription = undoLabel },
                ) { Icon(if (minus) PranaIcons.Add else PranaIcons.Remove, contentDescription = null) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            CounterTapControls {
                BigPad(
                    icon = if (minus) PranaIcons.Remove else PranaIcons.Add,
                    description = stringResource(
                        if (minus) Res.string.counter_count_down else Res.string.counter_add_one,
                    ),
                    reached = count.isGoalReached,
                    enabled = !count.isCompleted,
                    onTap = {
                        feedback()
                        onIntent(CounterIntent.Increment)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
internal fun ClassicLayout(count: Count, state: CounterState, onIntent: (CounterIntent) -> Unit) {
    val feedback = rememberTapFeedback(state.sound, state.haptics)
    val removeLabel = stringResource(Res.string.counter_remove_one)
    val addLabel = stringResource(Res.string.counter_add_one)
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            CountHeader(
                count,
                countDown = false,
                onEdit = { onIntent(CounterIntent.OpenDialog(CounterDialog.EditCount)) },
            )
            if (state.showsEyesClosedButton) EyesClosedButton(onIntent, Modifier.align(Alignment.TopEnd))
        }
        CounterTapControls {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                CounterButton(
                    onClick = {
                        feedback()
                        onIntent(CounterIntent.Decrement)
                    },
                    enabled = count.done > 0 && !count.isCompleted,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(112.dp)
                        .testTag(TestTags.MINUS)
                        .semantics { contentDescription = removeLabel },
                ) { Icon(PranaIcons.Remove, contentDescription = null, Modifier.size(40.dp)) }
                CounterButton(
                    onClick = {
                        feedback()
                        onIntent(CounterIntent.Increment)
                    },
                    enabled = !count.isCompleted,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(112.dp)
                        .testTag(TestTags.PLUS)
                        .semantics { contentDescription = addLabel },
                ) { Icon(PranaIcons.Add, contentDescription = null, Modifier.size(40.dp)) }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** Opens eyes-closed counting. At the top, away from the + that is tapped without looking. */
@Composable
private fun EyesClosedButton(onIntent: (CounterIntent) -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.eyes_closed_open)
    CounterButton(
        onClick = { onIntent(CounterIntent.OpenEyesClosed) },
        enabled = true,
        modifier = modifier
            .size(width = 56.dp, height = 48.dp)
            .testTag(TestTags.EYES_CLOSED_OPEN)
            .semantics { contentDescription = label },
    ) { Icon(PranaIcons.EyesClosed, contentDescription = null, Modifier.size(28.dp)) }
}

/** The −, + and eyes-closed buttons: a card with the sign in the main colour. */
@Composable
private fun CounterButton(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    content: @Composable RowScope.() -> Unit,
) = Button(
    onClick = onClick,
    enabled = enabled,
    shape = shape,
    colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.primary,
    ),
    contentPadding = PaddingValues(0.dp),
    modifier = modifier,
    content = content,
)

/** The big number (tap to edit) plus its goal and mala lines. */
@Composable
private fun CountHeader(
    count: Count,
    countDown: Boolean,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    compact: Boolean = false,
) {
    val shown = if (countDown) count.remaining ?: count.done else count.done
    val goal = count.goal
    val align = if (compact) Alignment.Start else Alignment.CenterHorizontally
    val description = stringResource(
        if (countDown) Res.string.counter_left_edit else Res.string.counter_done_edit,
        shown.toString(),
    )
    Column(horizontalAlignment = align, modifier = modifier) {
        Text(
            text = formatCount(shown),
            style = if (compact) MaterialTheme.typography.displaySmall else MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clickable(enabled = !count.isCompleted, onClick = onEdit)
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = description
                }
                .testTag(TestTags.COUNT),
        )
        Text(
            text = subline(count, countDown),
            style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
            textAlign = if (compact) TextAlign.Start else TextAlign.Center,
            color = if (count.isGoalReached) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Text(
            text = pluralStringResource(
                Res.plurals.counter_malas,
                count.malas,
                formatCount(count.malas),
                count.beads.toString(),
                MALA_BEADS.toString(),
            ),
            style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag(TestTags.MALAS),
        )
        if (goal != null) {
            val progress by animateFloatAsState(count.progress, label = "progress")
            Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
            ProgressBar(
                progress = { progress },
                color = goalColor(count.isGoalReached),
            )
        }
    }
}

@Composable
private fun subline(count: Count, countDown: Boolean): String {
    val goal = count.goal ?: return stringResource(Res.string.counter_japa_done)
    val done = formatCount(count.done)
    val over = count.done - goal
    return when {
        countDown && count.isGoalReached -> stringResource(Res.string.counter_goal_reached_down, done)
        countDown -> stringResource(Res.string.counter_left_of, formatCount(goal), done)
        count.isGoalReached && over > 0 -> stringResource(Res.string.counter_over, formatCount(goal), formatCount(over))
        count.isGoalReached -> stringResource(Res.string.counter_goal_reached, formatCount(goal))
        else -> stringResource(Res.string.counter_of_goal, formatCount(goal))
    }
}

private const val NIGHT_LUMINANCE = 0.5f
private const val DISABLED_ALPHA = 0.35f

@Composable
private fun BigPad(
    icon: ImageVector,
    description: String,
    reached: Boolean,
    onTap: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, label = "press")
    // At night the pad stays dark at the goal too, so the big button doesn't glare.
    val colors = MaterialTheme.colorScheme
    val night = colors.background.luminance() < NIGHT_LUMINANCE
    Surface(
        onClick = onTap,
        enabled = enabled,
        interactionSource = interaction,
        shape = RoundedCornerShape(28.dp),
        color = if (reached && !night) colors.tertiary else colors.surfaceContainerHighest,
        border = BorderStroke(1.dp, colors.tertiary).takeIf { reached && night },
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else DISABLED_ALPHA
            }
            .semantics { contentDescription = description }
            .testTag(TestTags.BIG_BUTTON),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = null,
                Modifier.size(96.dp),
                tint = when {
                    !reached -> colors.primary
                    night -> colors.tertiary
                    else -> colors.onTertiary
                },
            )
        }
    }
}

@Composable
internal fun NeedsGoal(onSetGoal: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(32.dp),
    ) {
        Text(
            stringResource(Res.string.counter_needs_goal),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(16.dp))
        PrimaryButton(onClick = onSetGoal, modifier = Modifier.testTag(TestTags.SET_GOAL)) {
            Text(stringResource(Res.string.counter_set_goal))
        }
    }
}

@Composable
internal fun goalColor(reached: Boolean, completed: Boolean = false) = when {
    completed -> MaterialTheme.colorScheme.onSurfaceVariant // locked counts are plain grey
    reached -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.primary
}

private const val PRESSED_SCALE = 0.97f
