package com.shivavashi.prana.domain.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.Vow
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** The user's sankalpas (vows). */
interface VowsRepository {
    /** Newest first, closed ones included. */
    fun observeVows(): Flow<List<Vow>>

    /** The japa of each day from [firstDay] on, over all counts. Days without any are left out. */
    suspend fun japaSince(firstDay: LocalDate): Outcome<Map<LocalDate, Long>>

    /** Stores [vow] as active under a new id, which is returned. */
    suspend fun create(vow: Vow): Outcome<Long>

    /** Stores [vow] with all its ticks and amounts in place of the one with its id; does nothing if that is closed. */
    suspend fun update(vow: Vow): Outcome<Unit>

    /** Ticks or unticks the action at [position] on [day]; does nothing if the vow is closed. */
    suspend fun setDone(id: Long, day: LocalDate, position: Int, isDone: Boolean): Outcome<Unit>

    /** Makes [amount] what was added on [day] towards the target; does nothing if the vow is closed. */
    suspend fun setAmount(id: Long, day: LocalDate, amount: Int): Outcome<Unit>

    /** Stores the result of [vow], its amounts and its new status; does nothing if it is closed already. */
    suspend fun close(vow: Vow): Outcome<Unit>

    suspend fun delete(id: Long): Outcome<Unit>

    /** Puts [vow] back as it was before it was closed or deleted, under the same id. */
    suspend fun restore(vow: Vow): Outcome<Unit>
}
