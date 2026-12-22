package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.LotusRepository
import com.shivavashi.prana.domain.repository.VowsRepository
import com.shivavashi.prana.model.LotusGrowth
import com.shivavashi.prana.model.MAX_POND_JAPA
import com.shivavashi.prana.model.VowStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The pond, what the user [added] to its japa, and the total it last showed (null before the first look). */
data class Lotus(val growth: LotusGrowth, val added: Long = 0, val seen: Long? = null)

class ObserveLotusUseCase(private val lotus: LotusRepository, private val vows: VowsRepository) {
    operator fun invoke(): Flow<Lotus> = combine(lotus.observeJapa(), vows.observeVows()) { japa, vows ->
        Lotus(
            growth = LotusGrowth(japa.total, diyas = vows.count { it.status == VowStatus.COMPLETED }),
            added = japa.added,
            seen = japa.seen,
        )
    }
}

/** Changes only the pond's total, never a count. Null goes back to the recorded japa. */
class EditLotusTotalUseCase(private val lotus: LotusRepository) {
    suspend operator fun invoke(total: Long?): Outcome<Unit> = lotus.setTotal(total?.coerceIn(0, MAX_POND_JAPA))
}

/** Call when the pond has shown [total], so its growth up to there isn't animated again. */
class MarkLotusSeenUseCase(private val lotus: LotusRepository) {
    suspend operator fun invoke(total: Long): Outcome<Unit> = lotus.markSeen(total)
}
