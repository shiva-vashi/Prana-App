package com.shivavashi.prana.data.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.database.ShortcutsQueries
import com.shivavashi.prana.domain.repository.ShortcutsRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** [ShortcutsRepository] over a table with at most one row. */
class ShortcutsRepositoryImpl(database: PranaDatabase, private val storage: StorageAccess) : ShortcutsRepository {

    private val shortcuts = database.shortcutsQueries

    /** Gives waiting changes their turn in the order they were made, as in [SettingsRepositoryImpl]. */
    private val changes = Mutex()

    override fun observe(): Flow<List<String>?> = storage.observeOne(shortcuts.selectChosen()) { it?.toIds() }

    // Not cancellable: leaving the page must not drop a change that is waiting for the one before it.
    override suspend fun update(change: (List<String>?) -> List<String>): Outcome<Unit> = withContext(NonCancellable) {
        changes.withLock {
            storage.catching {
                shortcuts.transaction { shortcuts.save(change(shortcuts.chosen())) }
            }
        }
    }
}

/** Null before the first choice. */
internal fun ShortcutsQueries.chosen(): List<String>? = selectChosen().executeAsOneOrNull()?.toIds()

internal fun ShortcutsQueries.save(ids: List<String>) {
    saveChosen(ids.joinToString(" "))
}

private fun String.toIds(): List<String> = split(' ').filter { it.isNotEmpty() }
