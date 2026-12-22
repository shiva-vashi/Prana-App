package com.shivavashi.prana.domain.repository

import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.model.JapaSource
import kotlinx.coroutines.flow.Flow

/** What the lotus grows from. */
interface LotusRepository {
    /** The japa the user chose; all of it at first. The count or group may have been deleted since. */
    fun observeSource(): Flow<JapaSource>

    suspend fun choose(source: JapaSource): Outcome<Unit>

    /** All japa ever recorded for [source], deleted counts included. Net, so it can be negative. */
    fun observeTotalJapa(source: JapaSource): Flow<Long>
}
