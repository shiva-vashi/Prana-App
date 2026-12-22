package com.shivavashi.prana.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.database.LotusEntity
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.repository.LotusRepository
import com.shivavashi.prana.model.JapaSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** [LotusRepository] over the daily history and the total a restored backup carried over. */
class LotusRepositoryImpl(database: PranaDatabase, private val dispatchers: DispatcherProvider) : LotusRepository {

    private val lotus = database.lotusQueries

    override fun observeSource(): Flow<JapaSource> =
        lotus.selectLotus().asFlow().mapToOneOrNull(dispatchers.io).map { it?.source ?: JapaSource.All }

    override suspend fun choose(source: JapaSource): Outcome<Unit> = withContext(dispatchers.io) {
        @Suppress("TooGenericExceptionCaught")
        try {
            lotus.transaction {
                lotus.ensureLotus()
                lotus.setSource(
                    countId = (source as? JapaSource.OfCount)?.countId,
                    groupId = (source as? JapaSource.OfGroup)?.groupId,
                )
            }
            Outcome.Success(Unit)
        } catch (error: Exception) {
            Outcome.Failure(AppError.Storage(error))
        }
    }

    override fun observeTotalJapa(source: JapaSource): Flow<Long> = when (source) {
        JapaSource.All -> lotus.totalJapa()
        is JapaSource.OfCount -> lotus.totalForCount(source.countId)
        is JapaSource.OfGroup -> lotus.totalForGroup(source.groupId)
    }.asFlow().mapToOne(dispatchers.io)

    private val LotusEntity.source: JapaSource?
        get() = groupId?.let(JapaSource::OfGroup) ?: countId?.let(JapaSource::OfCount)
}
