package com.shivavashi.prana.common

import com.shivavashi.prana.common.logging.DefaultLogger
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import kotlin.test.Test
import kotlin.test.assertTrue

class DefaultLoggerTest {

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
