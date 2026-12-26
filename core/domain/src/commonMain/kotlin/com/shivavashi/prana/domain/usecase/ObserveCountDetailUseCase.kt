package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.model.Count
import com.shivavashi.prana.model.CounterSettings
import com.shivavashi.prana.model.GroupProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** What is stored of one count's page. */
data class CountDetail(
    /** Null once the count is deleted. */
    val count: Count?,
    val settings: CounterSettings,
    /** Every group (by name), also those without this count. */
    val groups: List<GroupProgress>,
)

class ObserveCountDetailUseCase(
    private val counts: CountsUseCases,
    private val settings: ObserveCounterSettingsUseCase,
    private val groups: ObserveGroupProgressUseCase,
) {
    operator fun invoke(countId: Long): Flow<CountDetail> =
        combine(counts.observe(countId), settings(), groups(), ::CountDetail)
}
