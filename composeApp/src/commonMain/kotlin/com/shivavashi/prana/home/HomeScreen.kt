@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shivavashi.prana.generated.resources.Res
import com.shivavashi.prana.generated.resources.home_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * One section of the app on the Home page. To add a section, add a tile for it
 * in `AppNavHost` (and its route); the grid lays it out.
 */
data class HomeTile(
    /** Stable id, also the tile's test tag suffix. */
    val key: String,
    val icon: String,
    val title: StringResource,
    val subtitle: StringResource,
    val onClick: () -> Unit,
)

object HomeTags {
    const val GRID = "home_grid"
    const val TILE_PREFIX = "home_tile_"
}

/** The master page: a grid of the app's sections. */
@Composable
fun HomeScreen(tiles: List<HomeTile>) {
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(Res.string.home_title)) }) }) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(padding).testTag(HomeTags.GRID),
        ) {
            items(tiles, key = { it.key }) { tile -> Tile(tile) }
        }
    }
}

@Composable
private fun Tile(tile: HomeTile) {
    Card(
        onClick = tile.onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp).testTag(HomeTags.TILE_PREFIX + tile.key),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(16.dp)) {
            Text(tile.icon, style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(tile.title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                stringResource(tile.subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
