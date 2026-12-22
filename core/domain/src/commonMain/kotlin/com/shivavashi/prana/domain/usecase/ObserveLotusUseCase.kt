package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.domain.repository.LotusRepository
import com.shivavashi.prana.domain.repository.VowsRepository
import com.shivavashi.prana.model.LotusGrowth
import com.shivavashi.prana.model.VowStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ObserveLotusUseCase(private val lotus: LotusRepository, private val vows: VowsRepository) {
    operator fun invoke(): Flow<LotusGrowth> = combine(lotus.observeTotalJapa(), vows.observeVows()) { japa, vows ->
        LotusGrowth(japa, goldenFlowers = vows.count { it.status == VowStatus.COMPLETED })
    }
}
