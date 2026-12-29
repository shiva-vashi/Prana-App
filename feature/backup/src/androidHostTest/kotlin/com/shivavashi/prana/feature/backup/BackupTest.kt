package com.shivavashi.prana.feature.backup

import android.app.Application
import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.domain.usecase.BackupUseCases
import com.shivavashi.prana.domain.usecase.TodayProvider
import com.shivavashi.prana.model.BackupData
import com.shivavashi.prana.model.BackupReadResult
import com.shivavashi.prana.model.BackupRejection
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.testing.FakeBackupRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** The backup ViewModel, the page and the Android file reading and writing. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class BackupTest {

    private val repository = FakeBackupRepository()

    private val data = BackupData(
        createdAt = Instant.fromEpochMilliseconds(0),
        counts = listOf(Count(1, "Gayatri", 5, null, Instant.fromEpochMilliseconds(0))),
        groups = emptyList(),
        members = emptyList(),
        daily = emptyList(),
        settings = CounterSettings(),
    )

    private class FakeDocument(
        val contents: ByteArray = ByteArray(0),
        val fails: Boolean = false,
        val cancels: Boolean = false,
    ) : BackupDocument {
        var written: ByteArray? = null

        override suspend fun read(maxBytes: Int): ByteArray = if (fails) error("gone") else contents

        override suspend fun write(bytes: ByteArray): Boolean {
            if (fails) error("full")
            if (!cancels) written = bytes
            return !cancels
        }
    }

    private fun viewModel(): BackupViewModel {
        val dispatchers = object : DispatcherProvider {
            override val io = Dispatchers.Unconfined
            override val default = Dispatchers.Unconfined
            override val main = Dispatchers.Unconfined
        }
        return BackupViewModel(
            BackupUseCases(repository),
            dispatchers,
            TodayProvider { LocalDate(2026, 12, 21) },
        )
    }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun suggestsADatedName() = assertEquals("prana-backup-2026-12-21.json", viewModel().suggestedName())

    @Test
    fun saveWritesTheBackupAndReportsEachOutcome() = runTest {
        val vm = viewModel()
        val document = FakeDocument()
        vm.onIntent(BackupIntent.Save(document))
        assertContentEquals(repository.exportBytes, document.written)
        assertEquals(BackupState(message = BackupMessage.SAVED), vm.state.value)

        vm.onIntent(BackupIntent.Save(FakeDocument(cancels = true)))
        assertEquals(BackupState(), vm.state.value)

        vm.onIntent(BackupIntent.Save(FakeDocument(fails = true)))
        assertEquals(BackupMessage.SAVE_FAILED, vm.state.value.message)

        repository.failWrites = true
        vm.onIntent(BackupIntent.Save(document))
        assertEquals(BackupMessage.SAVE_FAILED, vm.state.value.message)
    }

    @Test
    fun leavingThePage_letsTheFileFinish() = runTest {
        val vm = viewModel()
        val disk = CompletableDeferred<Unit>()
        val document = object : BackupDocument {
            var isWritten = false

            override suspend fun read(maxBytes: Int) = ByteArray(0)

            override suspend fun write(bytes: ByteArray): Boolean {
                disk.await()
                isWritten = true
                return true
            }
        }
        vm.onIntent(BackupIntent.Save(document))
        vm.viewModelScope.cancel()
        disk.complete(Unit)
        assertTrue(document.isWritten)
    }

    @Test
    fun aRejectedOrUnreadableFileSaysWhy() = runTest {
        val vm = viewModel()
        mapOf(
            BackupRejection.TOO_LARGE to BackupMessage.TOO_LARGE,
            BackupRejection.INVALID to BackupMessage.INVALID,
            BackupRejection.NEWER_VERSION to BackupMessage.NEWER,
        ).forEach { (reason, message) ->
            repository.readResult = BackupReadResult.Rejected(reason)
            vm.onIntent(BackupIntent.Open(FakeDocument()))
            assertEquals(BackupState(message = message), vm.state.value)
        }
        vm.onIntent(BackupIntent.Open(FakeDocument(fails = true)))
        assertEquals(BackupMessage.READ_FAILED, vm.state.value.message)
        vm.onIntent(BackupIntent.PickerUnavailable)
        assertEquals(BackupMessage.NO_PICKER, vm.state.value.message)
        vm.onIntent(BackupIntent.MessageShown)
        assertNull(vm.state.value.message)
    }

    @Test
    fun restoreWaitsForConfirmation() = runTest {
        val vm = viewModel()
        repository.readResult = BackupReadResult.Ready(data)

        vm.onIntent(BackupIntent.Open(FakeDocument()))
        assertEquals(data, vm.state.value.pending)
        assertNull(repository.restored)

        vm.onIntent(BackupIntent.CancelRestore)
        assertEquals(BackupState(), vm.state.value)
        vm.onIntent(BackupIntent.ConfirmRestore)
        assertNull(repository.restored)

        vm.onIntent(BackupIntent.Open(FakeDocument()))
        vm.onIntent(BackupIntent.ConfirmRestore)
        assertEquals(data, repository.restored)
        assertEquals(BackupState(message = BackupMessage.RESTORED), vm.state.value)
    }

    @Test
    fun aFailedRestoreSaysNothingChanged() = runTest {
        val vm = viewModel()
        repository.readResult = BackupReadResult.Ready(data)
        vm.onIntent(BackupIntent.Open(FakeDocument()))
        repository.failWrites = true
        vm.onIntent(BackupIntent.ConfirmRestore)
        assertEquals(BackupState(message = BackupMessage.RESTORE_FAILED), vm.state.value)
    }

    @Test
    fun oneThingAtATime() = runTest {
        val vm = viewModel()
        val gate = CompletableDeferred<Unit>()
        val slow = object : BackupDocument {
            override suspend fun read(maxBytes: Int) = ByteArray(0)
            override suspend fun write(bytes: ByteArray): Boolean {
                gate.await()
                return true
            }
        }
        vm.onIntent(BackupIntent.Save(slow))
        assertTrue(vm.state.value.isBusy)
        val second = FakeDocument()
        vm.onIntent(BackupIntent.Save(second))
        assertNull(second.written)
        gate.complete(Unit)
        assertEquals(BackupState(message = BackupMessage.SAVED), vm.state.value)
    }

    @Test
    fun pageButtonsStartBackupAndRestore() = runComposeUiTest {
        var saves = 0
        var opens = 0
        setContent { BackupContent(BackupState(), {}, { saves++ }, { opens++ }, {}) }
        onNodeWithTag(BackupTags.SAVE).performClick()
        onNodeWithTag(BackupTags.RESTORE).performClick()
        assertEquals(1 to 1, saves to opens)
    }

    @Test
    fun busyPageDisablesItsButtons() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent { BackupContent(BackupState(isBusy = true), {}, {}, {}, {}) }
        onNodeWithTag(BackupTags.SAVE).assertIsNotEnabled()
        onNodeWithTag(BackupTags.RESTORE).assertIsNotEnabled()
        onNodeWithTag(BackupTags.BUSY).assertExists()
    }

    @Test
    fun confirmationCountsWhatTheFileHolds() = runComposeUiTest {
        val intents = mutableListOf<BackupIntent>()
        setContent { BackupContent(BackupState(pending = data), {}, {}, {}, { intents += it }) }
        onNodeWithText("This backup holds 1 count and 0 groups.", substring = true).assertExists()
        onNodeWithText("Cancel").performClick()
        onNodeWithTag(BackupTags.CONFIRM).performClick()
        assertEquals(listOf(BackupIntent.CancelRestore, BackupIntent.ConfirmRestore), intents)
    }

    @Test
    fun aMessageIsShownOnThePage() = runComposeUiTest {
        setContent { BackupContent(BackupState(message = BackupMessage.INVALID), {}, {}, {}, {}) }
        onNodeWithText("Nothing was changed.", substring = true).assertExists()
    }

    @Test
    fun everyMessageHasItsOwnWords() = runComposeUiTest {
        var message by mutableStateOf<BackupMessage?>(null)
        val texts = mutableSetOf<String>()
        setContent { message?.let { texts += stringResource(it.text) } }
        BackupMessage.entries.forEach {
            message = it
            waitForIdle()
        }
        assertEquals(BackupMessage.entries.size, texts.size)
    }

    /** Answers each picker with [answer], as the phone would after the user chose. */
    private class FakeRegistry(private val answer: () -> Uri?) :
        ActivityResultRegistry(),
        ActivityResultRegistryOwner {
        val asked = mutableListOf<Any?>()
        override val activityResultRegistry get() = this

        override fun <I, O> onLaunch(
            requestCode: Int,
            contract: ActivityResultContract<I, O>,
            input: I,
            options: ActivityOptionsCompat?,
        ) {
            asked += if (input is Array<*>) input.toList() else input
            dispatchResult(requestCode, answer())
        }
    }

    /** What the page hears after the user was asked for a new file and for a saved one. */
    private fun pick(registry: FakeRegistry): List<String> {
        val heard = mutableListOf<String>()
        runComposeUiTest {
            lateinit var picker: BackupFilePicker
            setContent {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides registry) {
                    picker = rememberBackupFilePicker({ heard += "create" }, { heard += "open" }, { heard += "error" })
                }
            }
            runOnIdle {
                picker.create("prana.json")
                picker.open()
            }
        }
        return heard
    }

    @Test
    fun aPickedFile_isHandedToThePage() {
        val registry = FakeRegistry { Uri.parse("content://files/prana.json") }
        assertEquals(listOf("create", "open"), pick(registry))
        assertEquals(listOf<Any?>("prana.json", listOf("*/*")), registry.asked)
    }

    @Test
    fun closingThePicker_doesNothing() = assertEquals(emptyList(), pick(FakeRegistry { null }))

    @Test
    fun aPhoneWithoutAFilePicker_isReported() =
        assertEquals(listOf("error", "error"), pick(FakeRegistry { throw ActivityNotFoundException() }))

    @Test
    fun documentWritesOverTheFileAndReadsOnlyUpToTheCap() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val file = File(context.cacheDir, "backup.json").apply { writeText("a much longer old file") }
        val document = UriBackupDocument(context.contentResolver, Uri.fromFile(file))

        assertTrue(document.write("0123456789".encodeToByteArray()))
        assertEquals("0123456789", file.readText())
        assertEquals("0123456789", document.read(10).decodeToString())
        assertEquals("01234", document.read(4).decodeToString())
    }
}
