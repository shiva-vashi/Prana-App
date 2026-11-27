package com.shivavashi.prana.data.mapper

import com.shivavashi.prana.database.JapaSessionEntity
import com.shivavashi.prana.model.JapaSession
import kotlinx.datetime.LocalDate

/** Storage row -> domain model. Keeps SQLDelight types behind the repository. */
internal fun JapaSessionEntity.toDomain(): JapaSession = JapaSession(
    date = LocalDate.parse(date),
    count = count.toInt(),
)
