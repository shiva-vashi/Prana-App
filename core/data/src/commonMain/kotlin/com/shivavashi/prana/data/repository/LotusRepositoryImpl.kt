package com.shivavashi.prana.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import com.shivavashi.prana.common.dispatcher.DispatcherProvider
import com.shivavashi.prana.database.PranaDatabase
import com.shivavashi.prana.domain.repository.LotusRepository
import kotlinx.coroutines.flow.Flow

/** [LotusRepository] over the daily history and the total a restored backup carried over. */
class LotusRepositoryImpl(database: PranaDatabase, private val dispatchers: DispatcherProvider) : LotusRepository {

    private val lotus = database.lotusQueries

    override fun observeTotalJapa(): Flow<Long> = lotus.totalJapa().asFlow().mapToOne(dispatchers.io)
}
