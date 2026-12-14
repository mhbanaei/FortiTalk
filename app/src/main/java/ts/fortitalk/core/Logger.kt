package ts.fortitalk.core

import android.util.Log

enum class LogLevel { V, D, I, W, E }

data class LogEntry(val level: LogLevel, val tag: String, val message: String, val timestamp: Long)

class Logger(private val clock: Clock) {
    private val buffer = ArrayDeque<LogEntry>(500)
    private val lock = Any()

    private val secretKeys = setOf("password", "pass", "pwd", "key", "token", "secret", "identity")

    fun redact(message: String): String {
        var result = message
        for (key in secretKeys) {
            val regex = Regex("(?i)($key\\s*[=:]\\s*)([^\\s,;]+)")
            result = regex.replace(result) { "${it.groupValues[1]}***" }
        }
        return result
    }

    fun v(tag: String, msg: String) { log(LogLevel.V, tag, msg) }
    fun d(tag: String, msg: String) { log(LogLevel.D, tag, msg) }
    fun i(tag: String, msg: String) { log(LogLevel.I, tag, msg) }
    fun w(tag: String, msg: String) { log(LogLevel.W, tag, msg) }
    fun e(tag: String, msg: String) { log(LogLevel.E, tag, msg) }

    private fun log(level: LogLevel, tag: String, msg: String) {
        if (!BuildConfigDebug && (level == LogLevel.V || level == LogLevel.D)) return
        val redacted = redact(msg)
        synchronized(lock) {
            if (buffer.size >= 500) buffer.removeFirst()
            buffer.addLast(LogEntry(level, tag, redacted, clock.now()))
        }
        when (level) {
            LogLevel.V -> Log.v(tag, redacted)
            LogLevel.D -> Log.d(tag, redacted)
            LogLevel.I -> Log.i(tag, redacted)
            LogLevel.W -> Log.w(tag, redacted)
            LogLevel.E -> Log.e(tag, redacted)
        }
    }

    fun recentEntries(): List<LogEntry> = synchronized(lock) { buffer.toList() }

    fun clear() = synchronized(lock) { buffer.clear() }
}

interface Clock { fun now(): Long }

class SystemClock : Clock { override fun now(): Long = System.currentTimeMillis() }

private val BuildConfigDebug: Boolean get() = ts.fortitalk.app.BuildConfig.DEBUG