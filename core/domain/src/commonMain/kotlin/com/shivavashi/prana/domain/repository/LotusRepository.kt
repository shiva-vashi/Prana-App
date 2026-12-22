package com.shivavashi.prana.domain.repository

import kotlinx.coroutines.flow.Flow

/** What the lotus grows from. */
interface LotusRepository {
    /** All japa ever recorded, deleted counts included. Net, so it can be negative. */
    fun observeTotalJapa(): Flow<Long>
}
