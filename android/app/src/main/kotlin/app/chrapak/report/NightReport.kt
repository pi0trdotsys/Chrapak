package app.chrapak.report

import app.chrapak.data.NightEntity
import app.chrapak.data.SnoreEventEntity
import app.chrapak.data.isBreathing
import app.chrapak.data.isSnoring
import app.chrapak.data.isUncertain
import app.chrapak.health.SleepStageType
import app.chrapak.health.StageSegment
import app.chrapak.health.VitalPoint
import app.chrapak.tr
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Numbers shown at the top of the morning report. Only episodes that are [isSnoring] count. */
data class NightStats(
    val nightMs: Long,
    val snoringMs: Long,
    val percent: Int,
    /** Episodes as the sleeper lived them: 60 s pieces closer than [NightReport.BOUT_GAP_MS] count as one. */
    val count: Int,
    /** Loudest episode in dBFS of the 100-2000 Hz band; null when there are no episodes. */
    val peakDb: Float?,
    val longest: SnoreEventEntity?,
    val score: Int,
    val tooShort: Boolean = false,
    /** Loud breathing: heard clearly, but breathing beat snoring. Shown apart, never in the score. */
    val breathingMs: Long = 0,
    /** Saved but the classifier was not sure: worth a listen, not counted. Zero when nothing uncertain. */
    val suspectCount: Int = 0,
) {
    val snoringMinutes: Int get() = (snoringMs / 60_000.0).roundToInt()
}

object NightReport {
    /** Snoring for this share of the night counts as the worst score, 100. */
    const val FULL_SCORE_SHARE = 0.30

    /** Recordings shorter than this (tests, short naps, a night just begun) get no score. */
    const val MIN_SCORED_MS = 30 * 60_000L

    fun valid(events: List<SnoreEventEntity>) = events.filter { it.isSnoring }

    /**
     * The clock hour with the most snoring, as (start of that hour, snoring ms in it), or null when
     * there is none. Episodes that cross an hour are split between the hours they touch.
     */
    fun busiestHour(events: List<SnoreEventEntity>, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): Pair<Long, Long>? {
        val byHour = sortedMapOf<Long, Long>()
        for (e in valid(events)) {
            var t = e.startMs
            val end = e.startMs + e.durationMs
            while (t < end) {
                val hourStart = java.time.Instant.ofEpochMilli(t).atZone(zone).withMinute(0).withSecond(0).withNano(0).toInstant().toEpochMilli()
                val hourEnd = hourStart + 3_600_000L
                val piece = min(end, hourEnd) - t
                byHour.merge(hourStart, piece, Long::plus)
                t += piece
            }
        }
        return byHour.maxByOrNull { it.value }?.toPair()
    }

    /** Pieces closer than this belong to one episode. */
    const val BOUT_GAP_MS = 15_000L

    /**
     * Snoring as the sleeper lived it: the detector cuts a long stretch into 60 s pieces, each with
     * its own clip, so an hour of snoring would read as sixty "episodes". Pieces with gaps of at
     * most [BOUT_GAP_MS] are joined back into one episode, spanning from the first to the last.
     */
    fun bouts(events: List<SnoreEventEntity>): List<SnoreEventEntity> {
        val out = mutableListOf<SnoreEventEntity>()
        for (e in events.sortedBy { it.startMs }) {
            val last = out.lastOrNull()
            val lastEnd = last?.let { it.startMs + it.durationMs }
            if (last != null && lastEnd != null && e.startMs - lastEnd <= BOUT_GAP_MS) {
                out[out.lastIndex] = last.copy(
                    durationMs = max(lastEnd, e.startMs + e.durationMs) - last.startMs,
                    peakDb = max(last.peakDb, e.peakDb),
                    confidence = max(last.confidence, e.confidence),
                )
            } else {
                out += e
            }
        }
        return out
    }

    fun stats(night: NightEntity, events: List<SnoreEventEntity>, nowMs: Long = System.currentTimeMillis()): NightStats {
        val valid = valid(events)
        val suspect = events.count { it.isUncertain }
        val lastEventEnd = valid.maxOfOrNull { it.startMs + it.durationMs } ?: night.sleepStartMs
        val end = night.sleepEndMs ?: max(lastEventEnd, nowMs)
        val nightMs = max(1L, max(end, lastEventEnd) - night.sleepStartMs)

        // The share of a few minutes says nothing about a night: short recordings get no score.
        val tooShort = nightMs < MIN_SCORED_MS

        val snoringMs = min(nightMs, valid.sumOf { it.durationMs })
        val share = snoringMs.toDouble() / nightMs
        val bouts = bouts(valid)

        return NightStats(
            nightMs = nightMs,
            snoringMs = snoringMs,
            percent = (share * 100).roundToInt(),
            count = bouts.size,
            peakDb = valid.maxOfOrNull { it.peakDb },
            longest = bouts.maxByOrNull { it.durationMs },
            score = if (tooShort) 0 else min(100, (share / FULL_SCORE_SHARE * 100).roundToInt()),
            tooShort = tooShort,
            suspectCount = suspect,
            breathingMs = events.filter { it.isBreathing }.sumOf { it.durationMs },
        )
    }

    fun scoreLabel(score: Int, tooShort: Boolean = false) = when {
        tooShort -> tr("Za krótka", "Too short")
        score < 40 -> tr("Lekkie", "Light")
        score < 70 -> tr("Umiarkowane", "Moderate")
        else -> tr("Silne", "Heavy")
    }

    fun stageAt(stages: List<StageSegment>, ms: Long): SleepStageType? =
        stages.firstOrNull { ms >= it.startMs && ms < it.endMs }?.stage

    /** Milliseconds of [events] that fall inside each stage. */
    fun snoringMsByStage(events: List<SnoreEventEntity>, stages: List<StageSegment>): Map<SleepStageType, Long> {
        val out = mutableMapOf<SleepStageType, Long>()
        for (segment in stages) {
            for (event in valid(events)) {
                val overlap = min(segment.endMs, event.startMs + event.durationMs) - max(segment.startMs, event.startMs)
                if (overlap > 0) out.merge(segment.stage, overlap, Long::plus)
            }
        }
        return out
    }

    /**
     * How many times more often snoring happens in REM than in other sleep stages, per minute of
     * stage time. Null unless both groups have data, so a missing hypnogram never invents a result.
     */
    fun remRatio(events: List<SnoreEventEntity>, stages: List<StageSegment>): Double? {
        val sleepStages = stages.filter { it.stage != SleepStageType.AWAKE }
        val remMs = sleepStages.filter { it.stage == SleepStageType.REM }.sumOf { it.durationMs }
        val otherMs = sleepStages.filter { it.stage != SleepStageType.REM }.sumOf { it.durationMs }
        if (remMs <= 0 || otherMs <= 0) return null
        val byStage = snoringMsByStage(events, sleepStages)
        val remSnore = byStage[SleepStageType.REM] ?: 0L
        val otherSnore = byStage.filterKeys { it != SleepStageType.REM }.values.sum()
        if (otherSnore <= 0) return null
        return (remSnore.toDouble() / remMs) / (otherSnore.toDouble() / otherMs)
    }

    data class SpO2Dip(val value: Double, val tsMs: Long)

    /** Lowest SpO2 from the start of any episode until [afterMs] after it ends; null without samples. */
    fun lowestSpo2NearEvents(
        events: List<SnoreEventEntity>,
        spo2: List<VitalPoint>,
        afterMs: Long = 90_000,
    ): SpO2Dip? {
        val windows = valid(events).map { it.startMs to it.startMs + it.durationMs + afterMs }
        return spo2
            .filter { p -> windows.any { (from, to) -> p.tsMs in from..to } }
            .minByOrNull { it.value }
            ?.let { SpO2Dip(it.value, it.tsMs) }
    }

    /** Lowest SpO2 of the whole night, to compare with the value near episodes. */
    fun lowestSpo2(spo2: List<VitalPoint>): SpO2Dip? =
        spo2.minByOrNull { it.value }?.let { SpO2Dip(it.value, it.tsMs) }
}
