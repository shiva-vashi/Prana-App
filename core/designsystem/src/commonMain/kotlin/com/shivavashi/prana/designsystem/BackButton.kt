package com.shivavashi.prana.designsystem

import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.shivavashi.prana.designsystem.generated.resources.Res
import com.shivavashi.prana.designsystem.generated.resources.action_back
import org.jetbrains.compose.resources.stringResource

/** The "←" of a page's top bar; a screen reader says "Back". */
@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.action_back)
    IconButton(onClick = onClick, modifier = modifier.semantics { contentDescription = label }) {
        Text("←", style = MaterialTheme.typography.titleLarge)
    }
}
