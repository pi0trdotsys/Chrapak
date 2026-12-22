package app.chrapak.detection

import kotlin.math.roundToInt

/** One episode the gate opened, with what was decided about it. */
data class JudgedEpisode(
    val startMs: Long,
    val durationMs: Long,
    val peakDb: Float,
    /** Best "Snoring" score of the episode; 0 when the model never ran. */
    val snoring: Float,
    /** Best awake-sound score (speech, television, music...). */
    val awake: Float,
    val rhythm: Float,
    /** How many windows the model looked at. */
    val windows: Int,
    val kept: Boolean,
    /** Kept as counted snoring (as opposed to kept as uncertain). */
    val counted: Boolean,
    val reason: String,
    /** Audio of a dropped episode, only when the night keeps it for review; otherwise null. */
    val pcm: ShortArray? = null,
    /** What the model heard most, best first, with the best probability over the episode. */
    val topClasses: List<Pair<String, Float>> = emptyList(),
)

/** A dropped episode whose audio was kept for review in diagnostic mode. */
data class DiagnosticClip(
    val file: String,
    val startMs: Long,
    val durationMs: Long,
    val snoring: Float,
    val awake: Float,
    val reason: String,
    val topClasses: List<Pair<String, Float>> = emptyList(),
)

/**
 * What happened during one recording, in numbers: how long it listened, how often the gate opened,
 * what the model said and why sounds were dropped. Without it an empty report cannot tell a quiet
 * night from a detector that throws everything away. Plain counters; saved as `key=value` lines.
 */
class NightDiagnostics {
    var listenedMs = 0L
    var phoneInUseMs = 0L
    /** Time the microphone was unavailable and being reopened. */
    var micDownMs = 0L
    var frames = 0L
    var activeFrames = 0L
    var counted = 0
    var uncertain = 0
    var tooShort = 0
    val dropped = sortedMapOf<String, Int>()
    /** The class the model heard most in each dropped episode, counted: what the dropped sounds were. */
    val droppedHeard = sortedMapOf<String, Int>()
    var bestDroppedSnoring = 0f
    var bestDroppedAtMs = 0L

    /** How many episodes reached each best "Snoring" score; see [BUCKETS]. */
    val scoreBuckets = IntArray(BUCKETS.size)
    private val floors = mutableListOf<Float>()
    private val peaks = mutableListOf<Float>()
    var micSource: String? = null
    var classifierLoaded = false
    var thresholdDb: Float? = null
    var endReason: String? = null
    val clips = mutableListOf<DiagnosticClip>()

    /** Time counted as phone use, by what caused it: screen, playback, call. */
    val inUseBy = sortedMapOf<String, Long>()

    /** Once per read from the microphone; [inUseReason] says why the phone counted as in use. */
    fun onChunk(ms: Long, inUse: Boolean, gate: GateDiagnostics, inUseReason: String? = null) {
        listenedMs += ms
        if (inUse) {
            phoneInUseMs += ms
            inUseBy.merge(inUseReason ?: "?", ms, Long::plus)
        }
        frames += gate.frames
        activeFrames += gate.activeFrames
        // One sample of the floor and the loudest frame per chunk is plenty for percentiles.
        if (gate.frames > 0) {
            floors += gate.noiseFloorDb
            if (gate.peakDb.isFinite()) peaks += gate.peakDb
            if (floors.size > MAX_SAMPLES) thin()
        }
    }

    fun onTooShort() {
        tooShort++
    }

    fun onEpisode(e: JudgedEpisode) {
        if (e.windows > 0) scoreBuckets[BUCKETS.indexOfLast { e.snoring >= it }.coerceAtLeast(0)]++
        when {
            e.kept && e.counted -> counted++
            e.kept -> uncertain++
            else -> {
                dropped.merge(e.reason, 1, Int::plus)
                e.topClasses.firstOrNull()?.let { droppedHeard.merge(it.first, 1, Int::plus) }
                if (e.snoring > bestDroppedSnoring) {
                    bestDroppedSnoring = e.snoring
                    bestDroppedAtMs = e.startMs
                }
            }
        }
    }

    val gateOpenShare: Float get() = if (frames == 0L) 0f else activeFrames.toFloat() / frames
    fun floorMedianDb(): Float? = percentile(floors, 0.5f)
    fun peakP90Db(): Float? = percentile(peaks, 0.9f)

    fun toText(): String = buildString {
        fun line(k: String, v: Any?) { if (v != null) append(k).append('=').append(v).append('\n') }
        line("listenedMs", listenedMs)
        line("phoneInUseMs", phoneInUseMs)
        line("micDownMs", micDownMs)
        inUseBy.forEach { (why, ms) -> line("inUse.$why", ms) }
        line("frames", frames)
        line("activeFrames", activeFrames)
        line("counted", counted)
        line("uncertain", uncertain)
        line("tooShort", tooShort)
        dropped.forEach { (reason, n) -> line("dropped.$reason", n) }
        droppedHeard.forEach { (label, n) -> line("heard.$label", n) }
        line("bestDroppedSnoring", bestDroppedSnoring)
        line("bestDroppedAtMs", bestDroppedAtMs)
        line("scoreBuckets", scoreBuckets.joinToString(","))
        line("floorMedianDb", floorMedianDb())
        line("peakP90Db", peakP90Db())
        line("micSource", micSource)
        line("classifierLoaded", classifierLoaded)
        line("thresholdDb", thresholdDb)
        line("endReason", endReason)
        clips.forEach { c ->
            val top = c.topClasses.joinToString(";") { (label, p) -> "$label:$p" }
            line("clip", listOf(c.file, c.startMs, c.durationMs, c.snoring, c.awake, c.reason, top).joinToString("|"))
        }
    }

    /** Keeps every other sample: percentiles stay right, memory stays small over a long night. */
    private fun thin() {
        val f = floors.filterIndexed { i, _ -> i % 2 == 0 }
        val p = peaks.filterIndexed { i, _ -> i % 2 == 0 }
        floors.clear(); floors += f
        peaks.clear(); peaks += p
    }

    companion object {
        /** Lower edges of the score buckets: none, a trace, weak, uncertain, snoring, clear snoring. */
        val BUCKETS = floatArrayOf(0f, 0.02f, 0.05f, 0.10f, 0.30f, 0.50f)
        private const val MAX_SAMPLES = 4_000

        private fun percentile(values: List<Float>, p: Float): Float? {
            if (values.isEmpty()) return null
            val sorted = values.sorted()
            return sorted[((sorted.size - 1) * p).roundToInt()]
        }

        /** Reads what [toText] wrote. Unknown lines are skipped, so older files keep loading. */
        fun parse(text: String): Parsed {
            val values = mutableMapOf<String, String>()
            val dropped = sortedMapOf<String, Int>()
            val inUse = sortedMapOf<String, Long>()
            val heard = sortedMapOf<String, Int>()
            val clips = mutableListOf<DiagnosticClip>()
            for (raw in text.lineSequence()) {
                val i = raw.indexOf('=')
                if (i <= 0) continue
                val key = raw.substring(0, i)
                val value = raw.substring(i + 1)
                when {
                    key.startsWith("dropped.") -> value.toIntOrNull()?.let { dropped[key.removePrefix("dropped.")] = it }
                    key.startsWith("inUse.") -> value.toLongOrNull()?.let { inUse[key.removePrefix("inUse.")] = it }
                    key.startsWith("heard.") -> value.toIntOrNull()?.let { heard[key.removePrefix("heard.")] = it }
                    key == "clip" -> value.split('|').takeIf { it.size >= 6 }?.let { p ->
                        val top = p.getOrNull(6).orEmpty().split(';').mapNotNull { item ->
                            val i2 = item.lastIndexOf(':')
                            if (i2 <= 0) null else item.substring(0, i2) to (item.substring(i2 + 1).toFloatOrNull() ?: return@mapNotNull null)
                        }
                        clips += DiagnosticClip(p[0], p[1].toLong(), p[2].toLong(), p[3].toFloat(), p[4].toFloat(), p[5], top)
                    }
                    else -> values[key] = value
                }
            }
            return Parsed(values, dropped, clips, inUse, heard)
        }
    }

    /** A saved diagnostics file, for the report. */
    class Parsed(
        private val values: Map<String, String>,
        val dropped: Map<String, Int>,
        val clips: List<DiagnosticClip>,
        val inUseBy: Map<String, Long> = emptyMap(),
        val droppedHeard: Map<String, Int> = emptyMap(),
    ) {
        fun long(key: String) = values[key]?.toLongOrNull() ?: 0L
        fun int(key: String) = values[key]?.toIntOrNull() ?: 0
        fun float(key: String) = values[key]?.toFloatOrNull()
        fun string(key: String) = values[key]
        val scoreBuckets: List<Int> get() = values["scoreBuckets"]?.split(',')?.mapNotNull { it.toIntOrNull() } ?: emptyList()
    }
}
