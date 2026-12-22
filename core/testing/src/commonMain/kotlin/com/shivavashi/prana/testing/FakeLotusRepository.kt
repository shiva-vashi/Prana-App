package com.shivavashi.prana.testing

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.LotusRepository
import com.shivavashi.prana.model.JapaSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory [LotusRepository]; tests set the [totals]. */
class FakeLotusRepository(vararg totals: Pair<JapaSource, Long>) : LotusRepository {

    var failWrites: Boolean = false
    val totals = MutableStateFlow(mapOf(*totals))
    val source = MutableStateFlow<JapaSource>(JapaSource.All)

    override fun observeSource(): Flow<JapaSource> = source

    override suspend fun choose(source: JapaSource): Outcome<Unit> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        this.source.value = source
        return Outcome.Success(Unit)
    }

    override fun observeTotalJapa(source: JapaSource): Flow<Long> = totals.map { it[source] ?: 0 }
}
