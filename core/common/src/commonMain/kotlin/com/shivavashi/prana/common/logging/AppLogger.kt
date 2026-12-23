package com.shivavashi.prana.common.logging

/**
 * Leveled logging behind an interface. Features inject this instead
 * of calling println/Log directly. Never log PII or user content.
 */
interface AppLogger {
    fun debug(tag: String, message: String)
    fun info(tag: String, message: String)
    fun warn(tag: String, message: String, throwable: Throwable? = null)
    fun error(tag: String, message: String, throwable: Throwable? = null)
}

/** Simple multiplatform default. */
class DefaultLogger : AppLogger {
    override fun debug(tag: String, message: String) = log("DEBUG", tag, message, null)
    override fun info(tag: String, message: String) = log("INFO", tag, message, null)
    override fun warn(tag: String, message: String, throwable: Throwable?) = log("WARN", tag, message, throwable)
    override fun error(tag: String, message: String, throwable: Throwable?) = log("ERROR", tag, message, throwable)

    private fun log(level: String, tag: String, message: String, throwable: Throwable?) {
        println("[$level] $tag: $message")
        throwable?.printStackTrace()
    }
}
