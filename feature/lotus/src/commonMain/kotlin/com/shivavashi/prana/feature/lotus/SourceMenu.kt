package com.shivavashi.prana.feature.lotus

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import com.shivavashi.prana.domain.usecase.Lotus
import com.shivavashi.prana.feature.lotus.generated.resources.Res
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_source
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_source_all
import com.shivavashi.prana.feature.lotus.generated.resources.lotus_source_group
import com.shivavashi.prana.model.JapaSource
import org.jetbrains.compose.resources.stringResource

/** What the lotus grows from: all japa, one count or one group. Nothing to choose until there is a count. */
@Composable
internal fun SourceMenu(lotus: Lotus, onChoose: (JapaSource) -> Unit) {
    if (lotus.counts.isEmpty() && lotus.groups.isEmpty()) return
    var isOpen by remember { mutableStateOf(false) }
    val choices = buildList {
        add(JapaSource.All to stringResource(Res.string.lotus_source_all))
        lotus.counts.forEach { add(JapaSource.OfCount(it.id) to it.title) }
        lotus.groups.forEach {
            add(JapaSource.OfGroup(it.id) to stringResource(Res.string.lotus_source_group, it.name))
        }
    }
    Box {
        OutlinedButton(onClick = { isOpen = true }, modifier = Modifier.testTag(LotusTags.SOURCE)) {
            Text(
                stringResource(Res.string.lotus_source, choices.first { it.first == lotus.source }.second),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            choices.forEach { (source, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        isOpen = false
                        onChoose(source)
                    },
                )
            }
        }
    }
}
