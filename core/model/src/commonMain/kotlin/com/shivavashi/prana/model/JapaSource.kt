package com.shivavashi.prana.model

/** Which japa something follows. */
sealed interface JapaSource {
    data object All : JapaSource
    data class OfCount(val countId: Long) : JapaSource

    /** All of a group's counts together. */
    data class OfGroup(val groupId: Long) : JapaSource
}
