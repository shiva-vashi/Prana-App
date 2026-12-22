package com.shivavashi.prana.testing

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.VowsRepository
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory [VowsRepository]; tests can also set [vows] directly, newest first. */
class FakeVowsRepository : VowsRepository {

    var failWrites: Boolean = false
    val vows = MutableStateFlow(emptyList<Vow>())

    override fun observeVows(): Flow<List<Vow>> = vows

    override suspend fun create(vow: Vow): Outcome<Long> {
        val id = (vows.value.maxOfOrNull { it.id } ?: 0) + 1
        return write { vows.value = listOf(vow.copy(id = id)) + vows.value }.let {
            if (it is Outcome.Failure) it else Outcome.Success(id)
        }
    }

    override suspend fun close(vow: Vow): Outcome<Unit> = write {
        vows.value = vows.value.map { if (it.id == vow.id && it.status == VowStatus.ACTIVE) vow else it }
    }

    override suspend fun delete(id: Long): Outcome<Unit> = write {
        vows.value = vows.value.filterNot { it.id == id }
    }

    private inline fun write(block: () -> Unit): Outcome<Unit> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        block()
        return Outcome.Success(Unit)
    }
}
