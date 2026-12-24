package app.chrapak.data

import java.io.File

/** One line of the session log. */
data class SessionEntry(val atMs: Long, val kind: String, val detail: String)

/**
 * A short, append-only log of every start, end and microphone failure, kept apart from the nights.
 * A night that broke off after a few minutes, or a restart that failed at once and was dropped as
 * trivial, leaves no other trace; this log is how the report can say what interrupted listening.
 */
object SessionLog {
    const val START = "start"
    const val END = "end"
    const val MIC_ERROR = "mic-error"
    const val MIC_BACK = "mic-back"
    /** The "listening is not running" alert was shown; detail is the [app.chrapak.schedule.StandbyProblem]. */
    const val ALERT = "alert"
    private const val MAX_LINES = 500

    /** Ends that are part of normal use, not interruptions. */
    private val NORMAL_ENDS = listOf("zatrzymany", "koniec okna", "limit czasu", "czuwanie wyłączone", "koniec drzemki", "drzemka odwołana")

    fun file(filesDir: File) = File(filesDir, "diagnostics/sessions.log")

    @Synchronized
    fun append(filesDir: File, atMs: Long, kind: String, detail: String) {
        runCatching {
            val f = file(filesDir)
            f.parentFile?.mkdirs()
            val clean = detail.replace('\n', ' ').replace('|', '/')
            f.appendText("$atMs|$kind|$clean\n")
            // Trim now and then: a few hundred lines cover weeks of nights.
            if (f.length() > 64 * 1024) f.writeText(f.readLines().takeLast(MAX_LINES).joinToString("\n", postfix = "\n"))
        }
    }

    fun read(filesDir: File): List<SessionEntry> =
        runCatching { file(filesDir).readLines() }.getOrDefault(emptyList()).mapNotNull(::parse)

    fun parse(line: String): SessionEntry? {
        val parts = line.split('|', limit = 3)
        if (parts.size < 3) return null
        val at = parts[0].toLongOrNull() ?: return null
        return SessionEntry(at, parts[1], parts[2])
    }

    /**
     * Entries that belong to a night: from its start until shortly after it ended, or until the
     * next night started. Normal starts and ends are left out; what remains are the interruptions.
     */
    fun interruptions(entries: List<SessionEntry>, fromMs: Long, toMs: Long): List<SessionEntry> {
        val inRange = entries.filter { it.atMs in fromMs..toMs }
        return inRange.filter { e ->
            when (e.kind) {
                MIC_ERROR, MIC_BACK, ALERT -> true
                END -> NORMAL_ENDS.none { e.detail.startsWith(it) }
                START -> e.atMs > fromMs + 60_000 // a restart in the middle of the night
                else -> false
            }
        }
    }
}
