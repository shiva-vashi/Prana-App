package com.shivavashi.prana.testing

import com.shivavashi.prana.common.logging.AppLogger

/** Keeps the exception of every logged error, null for an error without one. */
class RecordingLogger : AppLogger {
    val errors = mutableListOf<Throwable?>()

    override fun debug(tag: String, message: String) = Unit
    override fun info(tag: String, message: String) = Unit
    override fun warn(tag: String, message: String, throwable: Throwable?) = Unit
    override fun error(tag: String, message: String, throwable: Throwable?) {
        errors += throwable
    }
}
