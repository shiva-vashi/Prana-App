package com.shivavashi.prana.testing

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.ShortcutsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory [ShortcutsRepository]; tests read and set [chosen]. Set [failWrites] to make every change fail. */
class FakeShortcutsRepository : ShortcutsRepository {

    var failWrites: Boolean = false

    val chosen = MutableStateFlow<List<String>?>(null)

    override fun observe(): Flow<List<String>?> = chosen

    override suspend fun update(change: (List<String>?) -> List<String>): Outcome<Unit> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        chosen.value = change(chosen.value)
        return Outcome.Success(Unit)
    }
}
