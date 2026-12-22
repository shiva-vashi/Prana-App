package com.shivavashi.prana.feature.settings.backup

import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import java.io.ByteArrayOutputStream
import java.io.IOException

// The Storage Access Framework: the app gets access to the one picked file, with no permission.
@Composable
actual fun rememberBackupFilePicker(
    onCreate: (BackupDocument) -> Unit,
    onOpen: (BackupDocument) -> Unit,
    onError: () -> Unit,
): BackupFilePicker {
    val resolver = LocalContext.current.contentResolver
    val create by rememberUpdatedState(onCreate)
    val open by rememberUpdatedState(onOpen)
    val createLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MIME_JSON)) { uri ->
        uri?.let { create(UriBackupDocument(resolver, it)) }
    }
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { open(UriBackupDocument(resolver, it)) }
    }
    return remember(createLauncher, openLauncher) {
        object : BackupFilePicker {
            override fun create(suggestedName: String) = launch { createLauncher.launch(suggestedName) }

            // Some file providers don't label .json files as JSON, so every type is offered.
            override fun open() = launch { openLauncher.launch(arrayOf("*/*")) }

            private fun launch(picker: () -> Unit) {
                try {
                    picker()
                } catch (_: ActivityNotFoundException) {
                    onError()
                }
            }
        }
    }
}

internal class UriBackupDocument(private val resolver: ContentResolver, private val uri: Uri) : BackupDocument {

    override suspend fun read(maxBytes: Int): ByteArray {
        val input = resolver.openInputStream(uri) ?: throw IOException("Can't open $uri")
        return input.use { stream ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (out.size() <= maxBytes) {
                val n = stream.read(buffer, 0, minOf(buffer.size, maxBytes + 1 - out.size()))
                if (n < 0) break
                out.write(buffer, 0, n)
            }
            out.toByteArray()
        }
    }

    override suspend fun write(bytes: ByteArray): Boolean {
        // "wt" truncates, so replacing a longer file leaves none of it behind.
        val output = resolver.openOutputStream(uri, "wt") ?: throw IOException("Can't write $uri")
        output.use { it.write(bytes) }
        return true
    }
}

private const val MIME_JSON = "application/json"
