package com.shivavashi.prana.testing

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.domain.repository.VowsRepository
import com.shivavashi.prana.model.Vow
import com.shivavashi.prana.model.VowStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate

/** In-memory [VowsRepository]; tests can also set [vows] directly, newest first. */
class FakeVowsRepository : VowsRepository {

    var failWrites: Boolean = false
    val vows = MutableStateFlow(emptyList<Vow>())

    /** What [japaSince] finds, or null if it can't be read. */
    var recordedJapa: Map<LocalDate, Long>? = emptyMap()

    override fun observeVows(): Flow<List<Vow>> = vows

    override suspend fun japaSince(firstDay: LocalDate): Outcome<Map<LocalDate, Long>> =
        recordedJapa?.let { japa -> Outcome.Success(japa.filterKeys { it >= firstDay }) }
            ?: Outcome.Failure(AppError.Storage())

    override suspend fun create(vow: Vow): Outcome<Long> {
        val id = (vows.value.maxOfOrNull { it.id } ?: 0) + 1
        return write { vows.value = listOf(vow.copy(id = id)) + vows.value }.let {
            if (it is Outcome.Failure) it else Outcome.Success(id)
        }
    }

    override suspend fun update(vow: Vow): Outcome<Unit> = write {
        vows.value = vows.value.map { if (it.id == vow.id && it.status == VowStatus.ACTIVE) vow else it }
    }

    override suspend fun setDone(id: Long, day: LocalDate, position: Int, isDone: Boolean): Outcome<Unit> = write {
        vows.value = vows.value.map { vow ->
            if (vow.id != id || vow.status != VowStatus.ACTIVE) return@map vow
            val before = vow.done[day].orEmpty()
            val after = if (isDone) before + position else before - position
            vow.copy(done = if (after.isEmpty()) vow.done - day else vow.done + (day to after))
        }
    }

    override suspend fun setAmount(id: Long, day: LocalDate, amount: Int): Outcome<Unit> = write {
        vows.value = vows.value.map { vow ->
            if (vow.id != id || vow.status != VowStatus.ACTIVE) return@map vow
            vow.copy(amounts = if (amount == 0) vow.amounts - day else vow.amounts + (day to amount))
        }
    }

    override suspend fun close(vow: Vow): Outcome<Unit> = write {
        vows.value = vows.value.map { if (it.id == vow.id && it.status == VowStatus.ACTIVE) vow else it }
    }

    override suspend fun delete(id: Long): Outcome<Unit> = write {
        vows.value = vows.value.filterNot { it.id == id }
    }

    override suspend fun restore(vow: Vow): Outcome<Unit> = write {
        vows.value = (vows.value.filterNot { it.id == vow.id } + vow).sortedByDescending { it.id }
    }

    private inline fun write(block: () -> Unit): Outcome<Unit> {
        if (failWrites) return Outcome.Failure(AppError.Storage())
        block()
        return Outcome.Success(Unit)
    }
}
