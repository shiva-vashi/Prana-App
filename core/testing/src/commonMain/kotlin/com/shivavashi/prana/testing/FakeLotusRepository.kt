package com.shivavashi.prana.testing

import com.shivavashi.prana.domain.repository.LotusRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory [LotusRepository]. */
class FakeLotusRepository : LotusRepository {

    val totalJapa = MutableStateFlow(0L)

    override fun observeTotalJapa(): Flow<Long> = totalJapa
}
