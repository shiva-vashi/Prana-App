package com.shivavashi.prana.domain.usecase

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.ShortcutsRepository
import com.shivavashi.prana.model.MAX_SHORTCUTS
import kotlinx.coroutines.flow.Flow

class ObserveShortcutsUseCase(private val shortcuts: ShortcutsRepository) {
    /** Null before the first choice. */
    operator fun invoke(): Flow<List<String>?> = shortcuts.observe()
}

class ChangeShortcutsUseCase(private val shortcuts: ShortcutsRepository) {
    /** Keeps each id once, and no more than [MAX_SHORTCUTS]. */
    suspend operator fun invoke(change: (List<String>?) -> List<String>): Outcome<Unit> =
        shortcuts.update { change(it).distinct().take(MAX_SHORTCUTS) }
}
