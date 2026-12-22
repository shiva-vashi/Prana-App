package com.shivavashi.prana.feature.settings.backup

import androidx.compose.runtime.Composable

/**
 * A file the user picked. [read] and [write] block on file work, so call them
 * off the main thread. Both throw if the file can't be used.
 */
interface BackupDocument {
    /** At most [maxBytes] + 1 bytes, so a longer file shows as too long without being loaded whole. */
    suspend fun read(maxBytes: Int): ByteArray

    /** Writes the whole file; false if the user cancelled. */
    suspend fun write(bytes: ByteArray): Boolean
}

/** Opens the system file picker. Cancelling it calls nothing back. */
interface BackupFilePicker {
    /** Asks where to save a new file, suggesting [suggestedName]. */
    fun create(suggestedName: String)

    /** Asks which file to open. */
    fun open()
}

/** [onError] is called if the phone has no file picker. */
@Composable
expect fun rememberBackupFilePicker(
    onCreate: (BackupDocument) -> Unit,
    onOpen: (BackupDocument) -> Unit,
    onError: () -> Unit,
): BackupFilePicker
