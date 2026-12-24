package app.chrapak.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Mirrors the `Night` type of the web prototype (`src/data/mock.ts`). */
@Entity(tableName = "nights")
data class NightEntity(
    @PrimaryKey val id: String,
    val sleepStartMs: Long,
    /** Null while the night is still being recorded. */
    val sleepEndMs: Long?,
    /** Comma-separated tag names; empty when none. */
    val tags: String = "",
    /** Computed after the night from stored events; null until then. */
    val snoreScore: Int? = null,
)

/** Mirrors the `SnoreEvent` type of the web prototype. Levels are dBFS, see `DetectedEvent`. */
@Entity(
    tableName = "snore_events",
    foreignKeys = [
        ForeignKey(
            entity = NightEntity::class,
            parentColumns = ["id"],
            childColumns = ["nightId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("nightId")],
)
data class SnoreEventEntity(
    @PrimaryKey val id: String,
    val nightId: String,
    val startMs: Long,
    val durationMs: Long,
    val peakDb: Float,
    val avgDb: Float,
    val confidence: Float,
    val clipPath: String?,
    val starred: Boolean = false,
    val falsePositive: Boolean = false,
    /** Windows in which "Snoring" beat "Breathing" (version 2; null for older recordings). */
    val snoreWins: Int? = null,
    /** Windows in which snoring or breathing reached the counting bar (version 2). */
    val voicedWindows: Int? = null,
    /** The sleeper's own verdict after listening: [LABEL_SNORING], [LABEL_BREATHING] or null. */
    val userLabel: String? = null,
    /** How tonal the sound is, 0..1: snoring vibrates, breathing hisses. A preview, not used to decide. */
    val tonality: Float? = null,
    /**
     * The same two counts summed over the whole stretch this piece belongs to (pieces with gaps of at
     * most 15 s), filled in when the night ends. A continuous stretch is judged as a whole, so it is
     * not cut into alternating snoring and breathing as its pieces wobble around the line (version 3).
     */
    val boutWins: Int? = null,
    val boutVoiced: Int? = null,
)

const val LABEL_SNORING = "snoring"
const val LABEL_BREATHING = "breathing"

/** Where an episode lands. */
enum class EpisodeKind { SNORING, BREATHING, UNCERTAIN, FALSE_ALARM }

/** Share of voiced windows snoring won in this piece, or null when unknown (older recordings, or nothing voiced). */
val SnoreEventEntity.snoreShare: Float?
    get() = voicedWindows?.takeIf { it > 0 }?.let { (snoreWins ?: 0).toFloat() / it }

/** The same share over the whole stretch, which is what decides; the piece's own when not yet known. */
val SnoreEventEntity.decidingShare: Float?
    get() = boutVoiced?.takeIf { it > 0 }?.let { (boutWins ?: 0).toFloat() / it } ?: snoreShare

/**
 * Where an episode lands, decided when it is read, so a new boundary applies to old nights too.
 * The sleeper's own label wins; then the model: clearly heard and snoring beat breathing in at least
 * [SnoreBoundary.share] of the windows is snoring, clearly heard otherwise is loud breathing.
 * Recordings from before the snoring/breathing split only have their best score.
 */
val SnoreEventEntity.kind: EpisodeKind
    get() = kindOf(confidence, boutWins ?: snoreWins, boutVoiced ?: voicedWindows, userLabel, falsePositive)

/** Fewer windows than this with snoring or breathing clearly heard are too few to tell them apart. */
const val MIN_VOICED_WINDOWS = 3

/**
 * The rule behind [kind], also used when an episode is saved. One or two clearly heard windows can
 * give a "100%" share by chance, so such an episode is uncertain rather than snoring or breathing.
 */
fun kindOf(confidence: Float, snoreWins: Int?, voicedWindows: Int?, userLabel: String? = null, falsePositive: Boolean = false): EpisodeKind {
    val heard = confidence >= app.chrapak.detection.DetectionConfig.MIN_CONFIDENCE
    val share = voicedWindows?.takeIf { it > 0 }?.let { (snoreWins ?: 0).toFloat() / it }
    return when {
        falsePositive -> EpisodeKind.FALSE_ALARM
        userLabel == LABEL_SNORING -> EpisodeKind.SNORING
        userLabel == LABEL_BREATHING -> EpisodeKind.BREATHING
        !heard -> EpisodeKind.UNCERTAIN
        voicedWindows != null && voicedWindows in 1 until MIN_VOICED_WINDOWS -> EpisodeKind.UNCERTAIN
        share != null && share < SnoreBoundary.share -> EpisodeKind.BREATHING
        else -> EpisodeKind.SNORING
    }
}

/** Counts as snoring in the report. */
val SnoreEventEntity.isSnoring: Boolean get() = kind == EpisodeKind.SNORING

/** Loud breathing: shown and timed separately, never counted as snoring. */
val SnoreEventEntity.isBreathing: Boolean get() = kind == EpisodeKind.BREATHING

/** Saved, but the model heard snoring only weakly: worth a listen, not counted. */
val SnoreEventEntity.isUncertain: Boolean get() = kind == EpisodeKind.UNCERTAIN
