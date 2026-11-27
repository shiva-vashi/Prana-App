package com.shivavashi.prana.di

import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.verify
import kotlin.test.Test

/**
 * Fails the build (not the user's device) if any Koin binding can't be
 * resolved — the DI-integrity gate from Sections 6/9/12. Modules are merged
 * into one graph first, since verify() checks a single module in isolation.
 */
class AppModulesTest {
    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun koinGraphResolves() {
        val graph = module { includes(appModules) }
        graph.verify(extraTypes = listOf(Long::class))
    }
}
