@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.lotus

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.designsystem.formatCount
import com.shivavashi.prana.feature.lotus.generated.resources.Res
import com.shivavashi.prana.feature.lotus.generated.resources.action_back
import com.shivavashi.prana.feature.lotus.generated.resources.error_storage
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_explanation
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_explanation_chosen
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_flower_description
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_next
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_petals
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_pond
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_pond_counts
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_pond_description
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_pond_empty
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_pond_more
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_title
import com.shivavashi.prana.model.JapaSource
import com.shivavashi.prana.model.LOTUS_PETALS
import com.shivavashi.prana.model.LotusGrowth
import com.shivavashi.prana.model.MALA_BEADS
import org.jetbrains.compose.resources.stringResource

/** Stable tags for UI tests. */
object LotusTags {
    const val SOURCE = "lotus_source"
    const val FLOWER = "lotus_flower"
    const val POND = "lotus_pond"
}

/** The growing flower, and below it the pond with the finished ones. Nothing moves. */
@Composable
fun LotusScreen(state: LotusState, onIntent: (LotusIntent) -> Unit, onBack: () -> Unit) {
    val snackbars = remember { SnackbarHostState() }
    val errorText = stringResource(Res.string.error_storage)
    LaunchedEffect(state.hasError) {
        if (state.hasError) {
            snackbars.showSnackbar(errorText)
            onIntent(LotusIntent.DismissError)
        }
    }
    val backLabel = stringResource(Res.string.action_back)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.lotus_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = backLabel }) {
                        Text("←", style = MaterialTheme.typography.titleLarge)
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbars) },
    ) { padding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            state.lotus?.let { lotus ->
                SourceMenu(lotus) { onIntent(LotusIntent.Choose(it)) }
                Flower(lotus.growth, isForAll = lotus.source == JapaSource.All)
                PondSection(lotus.growth)
            }
        }
    }
}

@Composable
private fun Flower(growth: LotusGrowth, isForAll: Boolean) {
    val description = stringResource(Res.string.lotus_flower_description, growth.openPetals.toString())
    val outline = MaterialTheme.colorScheme.outlineVariant
    Canvas(
        Modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(8.dp)
            .testTag(LotusTags.FLOWER)
            .semantics {
                contentDescription = description
                role = Role.Image
            },
    ) { drawLotus(growth.openPetals, outline) }
    Text(
        stringResource(Res.string.lotus_petals, growth.openPetals.toString(), LOTUS_PETALS.toString()),
        style = MaterialTheme.typography.headlineSmall,
    )
    Text(stringResource(Res.string.lotus_next, growth.beads.toString(), MALA_BEADS.toString()))
    Text(
        stringResource(if (isForAll) Res.string.lotus_explanation else Res.string.lotus_explanation_chosen),
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PondSection(growth: LotusGrowth) {
    Text(
        stringResource(Res.string.lotus_pond),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp).semantics { heading() },
    )
    if (growth.flowers == 0L && growth.goldenFlowers == 0) {
        Text(stringResource(Res.string.lotus_pond_empty), Modifier.fillMaxWidth())
        return
    }
    val pond = pondOf(growth.flowers, growth.goldenFlowers)
    val flowers = formatCount(growth.flowers)
    val golden = formatCount(growth.goldenFlowers)
    val description = stringResource(Res.string.lotus_pond_description, flowers, golden)
    Canvas(
        Modifier
            .fillMaxWidth()
            .aspectRatio(POND_COLUMNS / pondRows(pond).toFloat())
            .testTag(LotusTags.POND)
            .semantics {
                contentDescription = description
                role = Role.Image
            },
    ) { drawPond(pond) }
    if (pond.more > 0) Text(stringResource(Res.string.lotus_pond_more, formatCount(pond.more)))
    Text(stringResource(Res.string.lotus_pond_counts, flowers, golden), Modifier.fillMaxWidth())
}
