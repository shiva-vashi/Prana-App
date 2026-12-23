package com.shivavashi.prana.data.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.repository.LotusRepository
import com.shivavashi.prana.domain.repository.PondJapa
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** [LotusRepository] over the daily history, the total a restored backup carried over, and the user's edit. */
class LotusRepositoryImpl(database: PranaDatabase, private val storage: StorageAccess) : LotusRepository {

    private val lotus = database.lotusQueries

    override fun observeJapa(): Flow<PondJapa> = combine(
        storage.observeOne(lotus.recordedJapa()) { checkNotNull(it) },
        storage.observeOne(lotus.selectLotus()) { it },
    ) { recorded, row -> PondJapa(recorded, added = row?.added ?: 0, seen = row?.seen) }.distinctUntilChanged()

    override suspend fun setTotal(total: Long?): Outcome<Unit> = write {
        lotus.setAdded(if (total == null) 0 else total - lotus.recordedJapa().executeAsOne())
    }

    override suspend fun markSeen(total: Long): Outcome<Unit> = write { lotus.setSeen(total) }

    private suspend fun write(change: () -> Unit): Outcome<Unit> = storage.catching {
        lotus.transaction {
            lotus.ensureLotus()
            change()
        }
    }
}
