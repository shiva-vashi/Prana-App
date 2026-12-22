package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.CountsRepository
import com.shivavashi.prana.domain.repository.GroupsRepository
import com.shivavashi.prana.domain.repository.LotusRepository
import com.shivavashi.prana.domain.repository.VowsRepository
import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CountGroup
import com.shivavashi.prana.model.JapaSource
import com.shivavashi.prana.model.LotusGrowth
import com.shivavashi.prana.model.VowStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest

/** The lotus, the japa it grows from, and what else it could grow from, by name. */
data class Lotus(
    val growth: LotusGrowth,
    val source: JapaSource = JapaSource.All,
    val counts: List<Count> = emptyList(),
    val groups: List<CountGroup> = emptyList(),
)

class ObserveLotusUseCase(
    private val lotus: LotusRepository,
    private val vows: VowsRepository,
    private val counts: CountsRepository,
    private val groups: GroupsRepository,
) {
    /** Golden flowers are the completed vows with the same source, or all of them. */
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<Lotus> =
        combine(lotus.observeSource(), counts.observeCounts(), groups.observeGroups()) { chosen, counts, groups ->
            val exists = when (chosen) {
                JapaSource.All -> true
                is JapaSource.OfCount -> counts.any { it.id == chosen.countId }
                is JapaSource.OfGroup -> groups.any { it.id == chosen.groupId }
            }
            Lotus(
                growth = LotusGrowth(japa = 0, goldenFlowers = 0),
                source = if (exists) chosen else JapaSource.All,
                counts = counts.sortedBy { it.title.lowercase() },
                groups = groups.sortedBy { it.name.lowercase() },
            )
        }.flatMapLatest { page ->
            combine(lotus.observeTotalJapa(page.source), vows.observeVows()) { japa, vows ->
                val golden = vows.count {
                    it.status == VowStatus.COMPLETED && (page.source == JapaSource.All || it.source == page.source)
                }
                page.copy(growth = LotusGrowth(japa, golden))
            }
        }
}

class ChooseLotusSourceUseCase(private val lotus: LotusRepository) {
    suspend operator fun invoke(source: JapaSource): Outcome<Unit> = lotus.choose(source)
}
