package com.shivavashi.prana.model

import kotlinx.datetime.LocalDate

/**
 * One day's japa count — the immutable domain model behind the counter slice.
 */
data class JapaSession(
    val date: LocalDate,
    val count: Int,
)
