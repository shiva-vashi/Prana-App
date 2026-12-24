package com.shivavashi.prana.designsystem

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.flow.collectLatest

/**
 * A rounded grey field to type in, with its [label], if any, in it and [supportingText] below. It has a single line, or
 * with [minLines] at least that many. While you type in it, the page scrolls to keep it above the keyboard.
 */
@Composable
fun PranaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String?,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    isError: Boolean = false,
    minLines: Int? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val fill = MaterialTheme.colorScheme.surfaceVariant
    val requester = remember { BringIntoViewRequester() }
    var isFocused by remember { mutableStateOf(false) }
    KeepAboveKeyboard(requester, isFocused)
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.bringIntoViewRequester(requester).onFocusChanged { isFocused = it.isFocused },
        label = label?.let { { Text(it) } },
        supportingText = supportingText?.let { { Text(it) } },
        isError = isError,
        singleLine = minLines == null,
        minLines = minLines ?: 1,
        keyboardOptions = keyboardOptions,
        shape = MaterialTheme.shapes.medium,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = fill,
            unfocusedContainerColor = fill,
            errorContainerColor = fill,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
        ),
    )
}

/** A page only follows a field that was fully visible before the keyboard opened, so ask again as it moves. */
@Composable
private fun KeepAboveKeyboard(requester: BringIntoViewRequester, isFocused: Boolean) {
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    LaunchedEffect(requester, isFocused, ime, density) {
        if (!isFocused) return@LaunchedEffect
        snapshotFlow { ime.getBottom(density) }.collectLatest {
            // The page gets its new height in this frame.
            withFrameNanos { }
            requester.bringIntoView()
        }
    }
}
