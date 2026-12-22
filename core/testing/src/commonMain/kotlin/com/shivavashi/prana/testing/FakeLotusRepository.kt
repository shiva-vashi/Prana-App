package com.shivavashi.prana.testing

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.LotusRepository
import com.shivavashi.prana.domain.repository.PondJapa
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** In-memory [LotusRepository]; tests set the [japa]. */
class FakeLotusRepository(recorded: Long = 0) : LotusRepository {

    var failWrites: Boolean = false
    val japa = MutableStateFlow(PondJapa(recorded))

    override fun observeJapa(): Flow<PondJapa> = japa

    override suspend fun setTotal(total: Long?): Outcome<Unit> =
        write { it.copy(added = if (total == null) 0 else total - it.recorded) }

    override suspend fun markSeen(total: Long): Outcome<Unit> = write { it.copy(seen = total) }

    private fun write(change: (PondJapa) -> PondJapa): Outcome<Unit> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        japa.update(change)
        return Outcome.Success(Unit)
    }
}
