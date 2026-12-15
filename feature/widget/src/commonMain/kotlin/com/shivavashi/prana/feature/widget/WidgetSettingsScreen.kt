@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.feature.widget.generated.resources.Res
import com.shivavashi.prana.feature.widget.generated.resources.action_back
import com.shivavashi.prana.feature.widget.generated.resources.widget_add
import com.shivavashi.prana.feature.widget.generated.resources.widget_add_already
import com.shivavashi.prana.feature.widget.generated.resources.widget_add_failed
import com.shivavashi.prana.feature.widget.generated.resources.widget_add_manual
import com.shivavashi.prana.feature.widget.generated.resources.widget_interval_1h
import com.shivavashi.prana.feature.widget.generated.resources.widget_interval_30m
import com.shivavashi.prana.feature.widget.generated.resources.widget_interval_6h
import com.shivavashi.prana.feature.widget.generated.resources.widget_interval_daily
import com.shivavashi.prana.feature.widget.generated.resources.widget_interval_header
import com.shivavashi.prana.feature.widget.generated.resources.widget_interval_manual
import com.shivavashi.prana.feature.widget.generated.resources.widget_next_verse
import com.shivavashi.prana.feature.widget.generated.resources.widget_preview_header
import com.shivavashi.prana.feature.widget.generated.resources.widget_preview_loading
import com.shivavashi.prana.feature.widget.generated.resources.widget_preview_none
import com.shivavashi.prana.feature.widget.generated.resources.widget_preview_reference
import com.shivavashi.prana.feature.widget.generated.resources.widget_preview_title
import com.shivavashi.prana.feature.widget.generated.resources.widget_show_explanation
import com.shivavashi.prana.feature.widget.generated.resources.widget_show_header
import com.shivavashi.prana.feature.widget.generated.resources.widget_show_hint
import com.shivavashi.prana.feature.widget.generated.resources.widget_show_reference
import com.shivavashi.prana.feature.widget.generated.resources.widget_show_translation
import com.shivavashi.prana.feature.widget.generated.resources.widget_show_word_meanings
import com.shivavashi.prana.feature.widget.generated.resources.widget_theme_dark
import com.shivavashi.prana.feature.widget.generated.resources.widget_theme_header
import com.shivavashi.prana.feature.widget.generated.resources.widget_theme_light
import com.shivavashi.prana.feature.widget.generated.resources.widget_theme_system
import com.shivavashi.prana.feature.widget.generated.resources.widget_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** Stable tags for UI tests. */
object WidgetTags {
    const val LIST = "widget_settings"
    const val PREVIEW = "widget_preview"
    const val NEXT = "widget_next"
    const val ADD = "widget_add"
    const val THEME_PREFIX = "widget_theme_"
    const val SHOW_PREFIX = "widget_show_"
    const val INTERVAL_PREFIX = "widget_interval_"
}

private val themeLabels = mapOf(
    WidgetTheme.SYSTEM to Res.string.widget_theme_system,
    WidgetTheme.LIGHT to Res.string.widget_theme_light,
    WidgetTheme.DARK to Res.string.widget_theme_dark,
)

private val fieldLabels = mapOf(
    DisplayField.REFERENCE to Res.string.widget_show_reference,
    DisplayField.TRANSLATION to Res.string.widget_show_translation,
    DisplayField.EXPLANATION to Res.string.widget_show_explanation,
    DisplayField.WORD_MEANINGS to Res.string.widget_show_word_meanings,
)

private val intervalLabels = mapOf(
    RefreshInterval.MINUTES_30 to Res.string.widget_interval_30m,
    RefreshInterval.HOURLY to Res.string.widget_interval_1h,
    RefreshInterval.HOURS_6 to Res.string.widget_interval_6h,
    RefreshInterval.DAILY to Res.string.widget_interval_daily,
    RefreshInterval.MANUAL to Res.string.widget_interval_manual,
)

/** The Gita widget page. */
@Composable
fun WidgetSettingsScreen(state: WidgetSettingsState, onIntent: (WidgetSettingsIntent) -> Unit, onBack: () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.addFailed, state.alreadyAdded) {
        val message = when {
            state.addFailed -> Res.string.widget_add_failed
            state.alreadyAdded -> Res.string.widget_add_already
            else -> return@LaunchedEffect
        }
        snackbar.showSnackbar(getString(message))
        onIntent(WidgetSettingsIntent.DismissMessage)
    }
    val backLabel = stringResource(Res.string.action_back)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.widget_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = backLabel }) {
                        Text("←", style = MaterialTheme.typography.titleLarge)
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize().padding(padding).testTag(WidgetTags.LIST),
        ) {
            item { Header(Res.string.widget_preview_header) }
            item { VersePreview(state) }
            item { PreviewActions(state, onIntent) }

            item { Header(Res.string.widget_theme_header) }
            item { ThemeChoice(state.settings.theme) { onIntent(WidgetSettingsIntent.SetTheme(it)) } }

            item { Header(Res.string.widget_show_header) }
            items(DisplayField.entries) { field ->
                SwitchRow(
                    label = stringResource(fieldLabels.getValue(field)),
                    checked = state.settings.shows(field),
                    tag = WidgetTags.SHOW_PREFIX + field.name,
                ) { onIntent(WidgetSettingsIntent.SetShown(field, it)) }
            }
            item { Hint(stringResource(Res.string.widget_show_hint)) }

            item { Header(Res.string.widget_interval_header) }
            items(RefreshInterval.entries) { interval ->
                RadioRow(
                    label = stringResource(intervalLabels.getValue(interval)),
                    selected = state.settings.interval == interval,
                    tag = WidgetTags.INTERVAL_PREFIX + interval.name,
                ) { onIntent(WidgetSettingsIntent.SetInterval(interval)) }
            }
        }
    }
}

/** The widget's own colours, so the preview looks like the real thing. */
private data class WidgetColors(val background: Color, val text: Color, val accent: Color)

private val LightWidget = WidgetColors(Color(0xFFFFF8EE), Color(0xFF3E2A14), Color(0xFFC1571B))
private val DarkWidget = WidgetColors(Color(0xFF2A2118), Color(0xFFF3E6D3), Color(0xFFFFA766))

@Composable
private fun widgetColors(theme: WidgetTheme): WidgetColors {
    val dark = when (theme) {
        WidgetTheme.SYSTEM -> isSystemInDarkTheme()
        WidgetTheme.LIGHT -> false
        WidgetTheme.DARK -> true
    }
    return if (dark) DarkWidget else LightWidget
}

@Composable
private fun VersePreview(state: WidgetSettingsState) {
    val colors = widgetColors(state.settings.theme)
    val settings = state.settings
    val verse = state.verse
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background, RoundedCornerShape(16.dp))
            .padding(16.dp)
            .testTag(WidgetTags.PREVIEW),
    ) {
        val title = if (verse != null && settings.showReference) {
            stringResource(Res.string.widget_preview_reference, verse.reference)
        } else {
            stringResource(Res.string.widget_preview_title)
        }
        Text(title, color = colors.accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        when {
            verse == null -> {
                val message = if (state.isLoadingVerse) {
                    Res.string.widget_preview_loading
                } else {
                    Res.string.widget_preview_none
                }
                PreviewText(stringResource(message), colors)
            }
            else -> {
                if (settings.showTranslation) PreviewText(verse.translation, colors)
                if (settings.showExplanation && verse.explanation.isNotBlank()) {
                    PreviewText(verse.explanation, colors, small = true)
                }
                if (settings.showWordMeanings && verse.wordMeanings.isNotBlank()) {
                    PreviewText(verse.wordMeanings, colors, small = true)
                }
            }
        }
    }
}

@Composable
private fun PreviewText(text: String, colors: WidgetColors, small: Boolean = false) {
    Text(
        text,
        color = colors.text,
        style = if (small) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun PreviewActions(state: WidgetSettingsState, onIntent: (WidgetSettingsIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { onIntent(WidgetSettingsIntent.NextVerse) },
                enabled = !state.isLoadingVerse,
                modifier = Modifier.weight(1f).testTag(WidgetTags.NEXT),
            ) { Text("↻  " + stringResource(Res.string.widget_next_verse)) }
            if (state.canAddToHomeScreen) {
                Button(
                    onClick = { onIntent(WidgetSettingsIntent.AddToHomeScreen) },
                    modifier = Modifier.weight(1f).testTag(WidgetTags.ADD),
                ) { Text(stringResource(Res.string.widget_add)) }
            }
        }
        if (!state.canAddToHomeScreen) Hint(stringResource(Res.string.widget_add_manual))
    }
}

@Composable
private fun ThemeChoice(selected: WidgetTheme, onSelect: (WidgetTheme) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        WidgetTheme.entries.forEachIndexed { index, theme ->
            SegmentedButton(
                selected = theme == selected,
                onClick = { onSelect(theme) },
                shape = SegmentedButtonDefaults.itemShape(index, WidgetTheme.entries.size),
                modifier = Modifier.testTag(WidgetTags.THEME_PREFIX + theme.name),
            ) { Text(stringResource(themeLabels.getValue(theme))) }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 4.dp)
            .testTag(tag),
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun RadioRow(label: String, selected: Boolean, tag: String, onSelect: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 2.dp)
            .testTag(tag),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
    }
}

@Composable
private fun Header(text: StringResource) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
