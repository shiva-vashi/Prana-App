package com.shivavashi.prana.feature.settings.backup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.designsystem.presentViewController
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfURL
import platform.Foundation.writeToURL
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.darwin.NSObject
import platform.posix.memcpy
import kotlin.coroutines.resume

// iOS exports an existing file, so the "where to save" picker opens from write(), once the bytes exist.
@Composable
actual fun rememberBackupFilePicker(
    onCreate: (BackupDocument) -> Unit,
    onOpen: (BackupDocument) -> Unit,
    onError: () -> Unit,
): BackupFilePicker {
    val create by rememberUpdatedState(onCreate)
    val open by rememberUpdatedState(onOpen)
    val dispatchers = koinInject<DispatcherProvider>()
    return remember(dispatchers) {
        object : BackupFilePicker {
            // The picker holds its delegate weakly.
            private var delegate: PickerDelegate? = null

            override fun create(suggestedName: String) = create(ExportDocument(suggestedName, dispatchers))

            override fun open() {
                val picked = PickerDelegate { url -> url?.let { open(ImportedDocument(it)) } }
                delegate = picked
                val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeJSON), asCopy = true)
                picker.delegate = picked
                presentViewController(picker)
            }
        }
    }
}

private class PickerDelegate(private val onDone: (NSURL?) -> Unit) :
    NSObject(),
    UIDocumentPickerDelegateProtocol {

    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) =
        onDone(didPickDocumentsAtURLs.firstOrNull() as? NSURL)

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) = onDone(null)
}

/** The copy iOS made of the picked file, inside the app's sandbox. */
private class ImportedDocument(private val url: NSURL) : BackupDocument {

    @OptIn(ExperimentalForeignApi::class)
    override suspend fun read(maxBytes: Int): ByteArray {
        val size = url.path?.let { NSFileManager.defaultManager.attributesOfItemAtPath(it, null) }
            ?.get(NSFileSize) as? NSNumber
        // Too long: don't load it, just hand back enough bytes to be rejected.
        if (size != null && size.longLongValue > maxBytes) return ByteArray(maxBytes + 1)
        val data = NSData.dataWithContentsOfURL(url) ?: error("Can't read the file")
        return data.toByteArray()
    }

    override suspend fun write(bytes: ByteArray): Boolean = error("Opened for reading")
}

private class ExportDocument(private val name: String, private val dispatchers: DispatcherProvider) : BackupDocument {

    // The picker holds its delegate weakly.
    private var delegate: PickerDelegate? = null

    override suspend fun read(maxBytes: Int): ByteArray = error("Opened for writing")

    override suspend fun write(bytes: ByteArray): Boolean {
        val url = NSURL.fileURLWithPath(NSTemporaryDirectory() + name)
        check(bytes.toNSData().writeToURL(url, atomically = true)) { "Can't write the file" }
        return try {
            withContext(dispatchers.main) {
                suspendCancellableCoroutine { continuation ->
                    val done = PickerDelegate { picked -> continuation.resume(picked != null) }
                    delegate = done
                    val picker = UIDocumentPickerViewController(forExportingURLs = listOf(url), asCopy = true)
                    picker.delegate = done
                    presentViewController(picker)
                }
            }
        } finally {
            removeTemporary(url)
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun removeTemporary(url: NSURL) {
        NSFileManager.defaultManager.removeItemAtURL(url, null)
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun ByteArray.toNSData(): NSData =
    if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.convert()) }

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val out = ByteArray(length.convert())
    if (out.isNotEmpty()) out.usePinned { memcpy(it.addressOf(0), bytes, length) }
    return out
}
