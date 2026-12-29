package com.shivavashi.prana.data.repository

import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.logging.AppLogger
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.repository.WidgetButtonsRepository
import com.shivavashi.prana.model.WidgetButtons
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlin.time.Clock

/** Runs everything at once, on the test's own thread. */
internal val testDispatchers = object : DispatcherProvider {
    private val immediate: CoroutineDispatcher = Dispatchers.Unconfined
    override val io = immediate
    override val default = immediate
    override val main = immediate
}

/** Keeps what was logged as an error. */
internal class RecordingLogger : AppLogger {
    data class Entry(val message: String, val cause: Throwable?)

    val errors = mutableListOf<Entry>()

    override fun debug(tag: String, message: String) = Unit
    override fun info(tag: String, message: String) = Unit
    override fun warn(tag: String, message: String, throwable: Throwable?) = Unit
    override fun error(tag: String, message: String, throwable: Throwable?) {
        errors += Entry(message, throwable)
    }
}

internal fun testStorage(logger: AppLogger = RecordingLogger()) = StorageAccess(testDispatchers, logger)

internal fun testBackups(
    database: PranaDatabase,
    clock: Clock = Clock.System,
    widgets: WidgetButtonsRepository = FakeWidgetButtons(),
    logger: AppLogger = RecordingLogger(),
): BackupRepositoryImpl = BackupRepositoryImpl(database, testStorage(), testDispatchers, clock, widgets, logger)

/** A phone on which the widgets always have what was last restored. */
internal class FakeWidgetButtons(
    private val before: List<WidgetButtons> = emptyList(),
    private val failsToRestore: Boolean = false,
) : WidgetButtonsRepository {
    var restored: List<WidgetButtons>? = null
        private set

    override fun placed() = restored ?: before

    override fun restore(saved: List<WidgetButtons>) {
        check(!failsToRestore) { "no widgets" }
        restored = saved
    }

    override fun reset() {
        check(!failsToRestore) { "no widgets" }
        restored = emptyList()
    }
}
