package com.shivavashi.prana.feature.settings.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.usecase.CreateBackupUseCase
import com.shivavashi.prana.domain.usecase.ReadBackupUseCase
import com.shivavashi.prana.domain.usecase.RestoreBackupUseCase
import com.shivavashi.prana.domain.usecase.TodayProvider
import com.shivavashi.prana.model.BackupData
import com.shivavashi.prana.model.BackupReadResult
import com.shivavashi.prana.model.BackupRejection
import com.shivavashi.prana.model.MAX_BACKUP_BYTES
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What to tell the user once a backup or restore ends. */
enum class BackupMessage {
    SAVED,
    SAVE_FAILED,
    RESTORED,
    RESTORE_FAILED,
    READ_FAILED,
    TOO_LARGE,
    INVALID,
    NEWER,
    NO_PICKER,
}

data class BackupState(
    val isBusy: Boolean = false,
    /** A checked file waiting for the user to agree to replace everything. */
    val pending: BackupData? = null,
    val message: BackupMessage? = null,
)

sealed interface BackupIntent {
    /** The user chose where to save. */
    data class Save(val document: BackupDocument) : BackupIntent

    /** The user chose a file to restore. */
    data class Open(val document: BackupDocument) : BackupIntent
    data object ConfirmRestore : BackupIntent
    data object CancelRestore : BackupIntent
    data object PickerUnavailable : BackupIntent
    data object MessageShown : BackupIntent
}

/** Back up to a file the user picks, and restore from one after they confirm. */
class BackupViewModel(
    private val create: CreateBackupUseCase,
    private val read: ReadBackupUseCase,
    private val restore: RestoreBackupUseCase,
    private val dispatchers: DispatcherProvider,
    private val today: TodayProvider,
) : ViewModel() {

    private val _state = MutableStateFlow(BackupState())
    val state: StateFlow<BackupState> = _state.asStateFlow()

    fun suggestedName(): String = "prana-backup-${today.today()}.json"

    fun onIntent(intent: BackupIntent) {
        when (intent) {
            // Leaving the page must not leave half a file behind.
            is BackupIntent.Save -> run { withContext(NonCancellable) { save(intent.document) } }
            is BackupIntent.Open -> run { open(intent.document) }
            BackupIntent.ConfirmRestore -> {
                val data = _state.value.pending ?: return
                run {
                    when (restore(data)) {
                        is Outcome.Success -> BackupMessage.RESTORED
                        is Outcome.Failure -> BackupMessage.RESTORE_FAILED
                    }
                }
            }
            BackupIntent.CancelRestore -> _state.update { it.copy(pending = null) }
            BackupIntent.PickerUnavailable -> _state.update { it.copy(message = BackupMessage.NO_PICKER) }
            BackupIntent.MessageShown -> _state.update { it.copy(message = null) }
        }
    }

    /** Shows the app as busy while [work] runs, then its message. One piece of work at a time. */
    private fun run(work: suspend () -> BackupMessage?) {
        if (_state.value.isBusy) return
        _state.update { it.copy(isBusy = true, pending = null, message = null) }
        viewModelScope.launch {
            val message = work()
            _state.update { it.copy(isBusy = false, message = message) }
        }
    }

    private suspend fun save(document: BackupDocument): BackupMessage? {
        val bytes = when (val outcome = create()) {
            is Outcome.Success -> outcome.value
            is Outcome.Failure -> return BackupMessage.SAVE_FAILED
        }
        return onFile(BackupMessage.SAVE_FAILED) { if (document.write(bytes)) BackupMessage.SAVED else null }
    }

    private suspend fun open(document: BackupDocument): BackupMessage? = onFile(BackupMessage.READ_FAILED) {
        when (val result = read(document.read(MAX_BACKUP_BYTES))) {
            is BackupReadResult.Ready -> {
                _state.update { it.copy(pending = result.data) }
                null
            }
            is BackupReadResult.Rejected -> when (result.reason) {
                BackupRejection.TOO_LARGE -> BackupMessage.TOO_LARGE
                BackupRejection.INVALID -> BackupMessage.INVALID
                BackupRejection.NEWER_VERSION -> BackupMessage.NEWER
            }
        }
    }

    /** File providers throw all sorts of exceptions; each becomes [failed]. */
    private suspend fun onFile(failed: BackupMessage, work: suspend () -> BackupMessage?): BackupMessage? =
        withContext(dispatchers.io) {
            @Suppress("TooGenericExceptionCaught", "SwallowedException")
            try {
                work()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                failed
            }
        }
}
