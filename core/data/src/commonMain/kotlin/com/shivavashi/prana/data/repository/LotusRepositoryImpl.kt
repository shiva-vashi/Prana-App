package com.shivavashi.prana.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.repository.LotusRepository
import com.shivavashi.prana.domain.repository.PondJapa
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

/** [LotusRepository] over the daily history, the total a restored backup carried over, and the user's edit. */
class LotusRepositoryImpl(database: PranaDatabase, private val dispatchers: DispatcherProvider) : LotusRepository {

    private val lotus = database.lotusQueries

    override fun observeJapa(): Flow<PondJapa> = combine(
        lotus.recordedJapa().asFlow().mapToOne(dispatchers.io),
        lotus.selectLotus().asFlow().mapToOneOrNull(dispatchers.io),
    ) { recorded, row -> PondJapa(recorded, added = row?.added ?: 0, seen = row?.seen) }.distinctUntilChanged()

    override suspend fun setTotal(total: Long?): Outcome<Unit> = write {
        lotus.setAdded(if (total == null) 0 else total - lotus.recordedJapa().executeAsOne())
    }

    override suspend fun markSeen(total: Long): Outcome<Unit> = write { lotus.setSeen(total) }

    private suspend fun write(change: () -> Unit): Outcome<Unit> = withContext(dispatchers.io) {
        @Suppress("TooGenericExceptionCaught")
        try {
            lotus.transaction {
                lotus.ensureLotus()
                change()
            }
            Outcome.Success(Unit)
        } catch (error: Exception) {
            Outcome.Failure(AppError.Storage(error))
        }
    }
}
