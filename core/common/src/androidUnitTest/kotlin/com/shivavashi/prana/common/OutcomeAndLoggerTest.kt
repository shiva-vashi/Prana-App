package com.shivavashi.prana.common

import com.shivavashi.prana.common.error.AppError
import com.shivavashi.prana.common.error.Outcome
import com.shivavashi.prana.common.error.onFailure
import com.shivavashi.prana.common.error.onSuccess
import com.shivavashi.prana.common.logging.DefaultLogger
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OutcomeAndLoggerTest {

    @Test
    fun onSuccess_runsOnlyForSuccess() {
        var seen: Int? = null
        Outcome.Success(108).onSuccess { seen = it }.onFailure { seen = -1 }
        assertEquals(108, seen)
    }

    @Test
    fun onFailure_runsOnlyForFailure() {
        var seen: AppError? = null
        val error = AppError.Validation("Target must be positive")
        Outcome.Failure(error).onSuccess { seen = AppError.Unknown() }.onFailure { seen = it }
        assertEquals(error, seen)
    }

    @Test
    fun appErrors_keepTheirCause() {
        val cause = IllegalStateException("disk full")
        assertEquals(cause, AppError.Network(cause).cause)
        assertEquals(cause, AppError.Unknown(cause).cause)
        assertNull(AppError.Validation("Name is required").cause)
    }

    @Test
    fun defaultLogger_printsLevelTagAndMessage() {
        val out = ByteArrayOutputStream()
        val original = System.out
        System.setOut(PrintStream(out, true))
        try {
            val logger = DefaultLogger()
            logger.debug("Counter", "tap")
            logger.info("Counter", "opened")
            logger.warn("Counter", "slow write", null)
            logger.error("Counter", "save failed", null)
        } finally {
            System.setOut(original)
        }
        val text = out.toString()
        listOf(
            "[DEBUG] Counter: tap",
            "[INFO] Counter: opened",
            "[WARN] Counter: slow write",
            "[ERROR] Counter: save failed",
        )
            .forEach { assertTrue(it in text, "missing: $it") }
    }
}
