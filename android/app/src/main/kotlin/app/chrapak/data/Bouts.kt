package app.chrapak.data

import app.chrapak.detection.DetectionConfig
import app.chrapak.report.NightReport

/**
 * Sums the snoring/breathing counts over each continuous stretch of a night. A stretch is a run of
 * clearly heard pieces (best score at least [DetectionConfig.MIN_CONFIDENCE], windows counted) with
 * gaps of at most [NightReport.BOUT_GAP_MS]. Returns, for every piece in a stretch, the stretch's
 * (wins, voiced); pieces outside any stretch are not in the map.
 */
fun boutTotals(events: List<SnoreEventEntity>): Map<String, Pair<Int, Int>> {
    val heard = events
        .filter { !it.falsePositive && it.confidence >= DetectionConfig.MIN_CONFIDENCE && (it.voicedWindows ?: 0) > 0 }
        .sortedBy { it.startMs }
    val out = mutableMapOf<String, Pair<Int, Int>>()
    var bout = mutableListOf<SnoreEventEntity>()
    fun flush() {
        if (bout.isEmpty()) return
        val totals = bout.sumOf { it.snoreWins ?: 0 } to bout.sumOf { it.voicedWindows ?: 0 }
        bout.forEach { out[it.id] = totals }
        bout = mutableListOf()
    }
    for (e in heard) {
        val last = bout.lastOrNull()
        if (last != null && e.startMs - (last.startMs + last.durationMs) > NightReport.BOUT_GAP_MS) flush()
        bout += e
    }
    flush()
    return out
}

/** Writes the stretch totals of one night into its pieces, and clears them from pieces no longer in a stretch. */
suspend fun harmonizeBouts(events: SnoreEventDao, nightId: String) {
    val pieces = events.forNight(nightId)
    val totals = boutTotals(pieces)
    for (e in pieces) {
        val (wins, voiced) = totals[e.id] ?: (null to null)
        if (e.boutWins != wins || e.boutVoiced != voiced) events.setBout(e.id, wins, voiced)
    }
}

/**
 * What happens when a night ends, however it ended: each continuous stretch is judged as a whole,
 * then the audio not worth a listen goes. Snoring keeps all of its clips.
 */
suspend fun judgeNight(events: SnoreEventDao, filesDir: java.io.File, nightId: String) {
    harmonizeBouts(events, nightId)
    trimBreathingClips(events, filesDir, nightId)
    trimUncertain(events, filesDir, nightId)
}

/** Uncertain episodes a night keeps for review: the most likely ones. */
const val UNCERTAIN_PER_NIGHT = 10

/**
 * Removes uncertain episodes beyond the [UNCERTAIN_PER_NIGHT] most likely. Runs after the stretches
 * are judged: a brief piece in the middle of a snoring stretch is snoring, not an uncertain episode.
 */
suspend fun trimUncertain(events: SnoreEventDao, filesDir: java.io.File, nightId: String) {
    val uncertain = events.forNight(nightId).filter { it.isUncertain && !it.starred }
    for (e in uncertain.sortedByDescending { it.confidence }.drop(UNCERTAIN_PER_NIGHT)) {
        e.clipPath?.let { java.io.File(filesDir, it).delete() }
        events.delete(e.id)
    }
}

/** Loud-breathing clips a night keeps: the ones closest to the line, worth a listen and a label. */
const val BREATHING_CLIPS_PER_NIGHT = 10

/**
 * Loud-breathing clips held while the night is still being recorded. A whole night of loud breathing is
 * about 900 MB of audio (a minute is 1.9 MB), which used to stay on the phone until the morning.
 */
const val BREATHING_CLIPS_WHILE_RECORDING = 60

/**
 * Removes the audio of loud breathing beyond the [keep] pieces in which snoring did best. The pieces stay, so their time still counts.
 */
suspend fun trimBreathingClips(events: SnoreEventDao, filesDir: java.io.File, nightId: String, keep: Int = BREATHING_CLIPS_PER_NIGHT) {
    val breathing = events.forNight(nightId).filter { it.isBreathing && it.clipPath != null && !it.starred && it.userLabel == null }
    for (e in breathing.sortedByDescending { it.snoreShare ?: 0f }.drop(keep)) {
        e.clipPath?.let { java.io.File(filesDir, it).delete() }
        events.setClipPath(e.id, null)
    }
}
