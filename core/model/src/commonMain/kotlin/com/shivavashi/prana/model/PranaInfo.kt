package com.shivavashi.prana.model

/**
 * Pure-Kotlin domain constants shared across every target. Exists in Phase 1 to
 * prove the `:core:model` library (prana.kmp.library) builds and that
 * `:composeApp` can depend on it. Domain models like JapaSession land in Phase 5.
 */
object PranaInfo {
    const val NAME: String = "Prana"
}
