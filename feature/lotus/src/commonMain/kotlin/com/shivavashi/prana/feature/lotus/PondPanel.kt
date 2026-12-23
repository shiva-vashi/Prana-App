package com.shivavashi.prana.feature.lotus

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.Hint
import com.shivavashi.prana.designsystem.PranaIcons
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.feature.lotus.generated.resources.Res
import com.shivavashi.prana.feature.lotus.generated.resources.pond_flower_worth
import com.shivavashi.prana.feature.lotus.generated.resources.pond_hint
import com.shivavashi.prana.feature.lotus.generated.resources.pond_next
import com.shivavashi.prana.feature.lotus.generated.resources.pond_next_red
import com.shivavashi.prana.feature.lotus.generated.resources.pond_not_drawn
import com.shivavashi.prana.feature.lotus.generated.resources.pond_section_description
import com.shivavashi.prana.feature.lotus.generated.resources.pond_total
import com.shivavashi.prana.feature.lotus.generated.resources.summary_title
import com.shivavashi.prana.model.LotusGrowth
import com.shivavashi.prana.model.PondSection
import org.jetbrains.compose.resources.stringResource

/** The four colours with their flowers in numbers. A tap shows only that colour in the pond, and another tap all. */
@Composable
internal fun SectionRow(growth: LotusGrowth, view: PondView) {
    Row(Modifier.fillMaxWidth().padding(8.dp), Arrangement.spacedBy(4.dp)) {
        PondSection.entries.forEach { section ->
            val isChosen = view.only == section
            SectionCard(section, growth, isChosen, Modifier.weight(1f)) { view.only = if (isChosen) null else section }
        }
    }
}

@Composable
private fun SectionCard(
    section: PondSection,
    growth: LotusGrowth,
    isChosen: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val name = stringResource(section.texts.name)
    val flowers = formatCount(growth.flowers(section))
    val description = stringResource(Res.string.pond_section_description, name, flowers)
    val surface = MaterialTheme.colorScheme.surface
    Surface(
        color = if (isChosen) section.tint.copy(alpha = CHOSEN).compositeOver(surface) else surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .selectable(isChosen, role = Role.Tab, onClick = onClick)
                .testTag(LotusTags.section(section))
                .semantics { contentDescription = description }
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            FlowerIcon(section, growth, Modifier.size(32.dp))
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
            GrowthBar(section, growth, Modifier.padding(top = 4.dp))
        }
    }
}

/** [section]'s full flower, faint until the first one has bloomed. */
@Composable
internal fun FlowerIcon(section: PondSection, growth: LotusGrowth, modifier: Modifier) {
    val photo = rememberPhoto(section.flower)
    val alpha = if (growth.flowersEver(section) > 0) 1f else NOT_YET
    Canvas(modifier) {
        drawPhoto(photo.forWidth(size.minDimension), center, size.minDimension / 2 * WITHOUT_LEAF, alpha = alpha)
    }
}

/** How far [section]'s next flower is. The words next to it say the same. */
@Composable
internal fun GrowthBar(section: PondSection, growth: LotusGrowth, modifier: Modifier = Modifier) {
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = TRACK)
    Box(modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(track)) {
        Box(Modifier.fillMaxWidth(growth.progress(section)).fillMaxHeight().background(section.tint, CircleShape))
    }
}

/**
 * In words: the chosen colour, or the pond's total. As high for both, so that the pond keeps its size. A tap opens the
 * summary.
 */
@Composable
internal fun Details(growth: LotusGrowth, section: PondSection?, onSummary: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                onClickLabel = stringResource(Res.string.summary_title),
                role = Role.Button,
                onClick = onSummary,
            )
            .testTag(LotusTags.SUMMARY)
            .heightIn(min = 100.dp)
            .padding(horizontal = 16.dp)
            .padding(bottom = 8.dp),
    ) {
        if (section == null) {
            LinkTitle(
                stringResource(Res.string.pond_total, formatCount(growth.japa.coerceAtLeast(0))),
                MaterialTheme.typography.titleLarge,
            )
            Text(stringResource(Res.string.pond_next_red, formatCount(growth.japaLeft(PondSection.RED))))
            Hint(stringResource(Res.string.pond_hint))
        } else {
            LinkTitle(stringResource(section.texts.title), MaterialTheme.typography.titleMedium)
            Hint(stringResource(section.texts.meaning))
            NextFlower(section, growth)
            val notDrawn = growth.flowers(section) - growth.drawn(section)
            if (notDrawn > 0) Hint(stringResource(Res.string.pond_not_drawn, formatCount(notDrawn)))
        }
    }
}

/** With an arrow, which hints that a tap leads somewhere. */
@Composable
private fun LinkTitle(text: String, style: TextStyle) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = style)
        // As large as the text, also with a large phone font size. Its own margin keeps it off the text.
        val size = with(LocalDensity.current) { style.fontSize.toDp() }
        Icon(PranaIcons.ChevronRight, contentDescription = null, Modifier.size(size), tint = linkColor())
    }
}

/** "Next flower: 89 japa to go" and, below it, "1 flower = 108 japa". */
@Composable
internal fun NextFlower(section: PondSection, growth: LotusGrowth) {
    Text(stringResource(Res.string.pond_next, formatCount(growth.japaLeft(section))))
    Hint(stringResource(Res.string.pond_flower_worth, formatCount(section.japaPerFlower)))
}

private fun LotusGrowth.japaLeft(section: PondSection) = section.japaPerFlower - japaTowardsNext(section)

/** Also when the theme was chosen in the app and isn't the phone's. */
@Composable
@ReadOnlyComposable
internal fun isDarkTheme(): Boolean = MaterialTheme.colorScheme.surface.luminance() < HALF

/** Saffron is too faint for text on a light bar, and maroon on a dark one. */
@Composable
@ReadOnlyComposable
internal fun linkColor(): Color =
    if (isDarkTheme()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary

private const val HALF = 0.5f
private const val CHOSEN = 0.22f
private const val NOT_YET = 0.35f
private const val TRACK = 0.12f

/** The photo has room for the leaf around the flower. */
private const val WITHOUT_LEAF = 1.2f
