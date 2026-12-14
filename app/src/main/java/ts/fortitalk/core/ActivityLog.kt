package ts.fortitalk.core

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ActivityEntry(
    val timeMs: Long,
    val level: String, // INFO, WARN, ERROR, ACTION
    val tag: String,
    val message: String,
)

/**
 * Persistent log of what the user did inside the app.
 * Saved to a file on the phone (app-private files/fortitalk_activity.log)
 * so the developer can read it later and debug wrong behavior.
 * Passwords are never written. Message text is never written, only length.
 */
object ActivityLog {
    private const val FILE_NAME = "fortitalk_activity.log"
    private const val MAX_MEMORY = 1000

    @Volatile private var file: File? = null
    private val lock = Any()
    private val memory = ArrayDeque<ActivityEntry>()

    private val _entries = MutableStateFlow<List<ActivityEntry>>(emptyList())
    val entries: StateFlow<List<ActivityEntry>> = _entries.asStateFlow()

    fun init(context: Context) {
        try {
            val f = File(context.applicationContext.filesDir, FILE_NAME)
            file = f
            synchronized(lock) {
                if (f.exists()) {
                    f.readLines().takeLast(MAX_MEMORY).forEach { line ->
                        parse(line)?.let { memory.addLast(it) }
                    }
                }
            }
            publish()
            info("APP", "Log started. App opened.")
        } catch (_: Exception) {
            // Logging must never crash the app.
        }
    }

    fun action(tag: String, message: String) = append("ACTION", tag, message)
    fun info(tag: String, message: String) = append("INFO", tag, message)
    fun warn(tag: String, message: String) = append("WARN", tag, message)
    fun error(tag: String, message: String, throwable: Throwable? = null) {
        val full = if (throwable != null) "$message | ${throwable.javaClass.simpleName}: ${throwable.message ?: ""}" else message
        append("ERROR", tag, full)
    }

    private fun append(level: String, tag: String, message: String) {
        try {
            val clean = redact(message.replace("\n", " ").take(600))
            val entry = ActivityEntry(System.currentTimeMillis(), level, tag, clean)
            synchronized(lock) {
                if (memory.size >= MAX_MEMORY) memory.removeFirst()
                memory.addLast(entry)
            }
            publish()
            val f = file
            if (f != null) {
                synchronized(lock) {
                    f.appendText(formatLine(entry) + "\n")
                }
            }
        } catch (_: Exception) {
            // Never crash the app because of logging.
        }
    }

    private fun publish() {
        _entries.value = synchronized(lock) { memory.reversed() }
    }

    fun clear() {
        synchronized(lock) {
            memory.clear()
            try { file?.writeText("") } catch (_: Exception) {}
        }
        publish()
        info("LOG", "Log cleared by user.")
    }

    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)
    private val fmtFull = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

    private fun formatLine(e: ActivityEntry): String =
        "${fmtFull.format(Date(e.timeMs))} [${e.level}] ${e.tag}: ${e.message}"

    private fun parse(line: String): ActivityEntry? {
        // format: yyyy-MM-dd HH:mm:ss [LEVEL] TAG: message
        return try {
            val datePart = line.substring(0, 19)
            val time = fmtFull.parse(datePart)?.time ?: return null
            val rest = line.substring(20)
            val levelEnd = rest.indexOf(']')
            val level = rest.substring(1, levelEnd)
            val after = rest.substring(levelEnd + 2)
            val colon = after.indexOf(':')
            val tag = after.substring(0, colon)
            val msg = after.substring(colon + 2)
            ActivityEntry(time, level, tag, msg)
        } catch (_: Exception) {
            null
        }
    }

    fun redact(message: String): String {
        var r = message
        val keys = listOf("password", "passwd", "pwd", "token", "secret", "privatekey", "private_key", "identitykey")
        for (k in keys) {
            val regex = Regex("(?i)($k\\s*[=:]\\s*)([^\\s,;]+)")
            r = regex.replace(r) { "${it.groupValues[1]}***" }
        }
        return r
    }
}
