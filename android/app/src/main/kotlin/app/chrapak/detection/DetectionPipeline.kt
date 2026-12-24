package app.chrapak.detection

/**
 * Second stage. Receives a window of audio and returns the probability (0..1) that it contains
 * snoring. It is only called while the cheap gate is active, which is what keeps the night cheap.
 * The planned implementation is YAMNet ("Snoring" class); see [GATE_ONLY_CONFIDENCE].
 */
interface SnoreClassifier {
    /** Number of samples (at the pipeline sample rate) one call expects. */
    val windowSamples: Int

    fun score(window: ShortArray): Float

    /**
     * What the window says about the person near the phone: awake and busy (speech, television,
     * music, typing, footsteps), snoring, or breathing. Used to confirm or call off a nap guess.
     */
    fun napEvidence(window: ShortArray): NapEvidence = NapEvidence(0f, 0f, 0f)

    /**
     * Everything one window says, from a single inference: snoring, and the awake sounds (speech,
     * television, music) that rule an episode out. The default only knows snoring.
     */
    fun evidence(window: ShortArray): NapEvidence = NapEvidence(awake = 0f, snoring = score(window), breathing = 0f)

    /** The most likely classes of the last window, best first; empty when the classifier cannot say. */
    val lastTopClasses: List<Pair<String, Float>> get() = emptyList()
}

/** Probabilities (0..1) from one window of audio, as far as the nap decision needs them. */
data class NapEvidence(val awake: Float, val snoring: Float, val breathing: Float)

/** An episode in which the phone was in use for this share of its time or more is dropped. */
const val PHONE_USE_DROP_SHARE = 0.2f

/** How many classes per episode the diagnostics keep. */
const val TOP_CLASSES = 3

/** Confidence reported for events accepted by the gate alone, when no classifier is installed. */
const val GATE_ONLY_CONFIDENCE = 0.5f

data class DetectionConfig(
    val gate: GateConfig = GateConfig(),
    val preRollMs: Int = 5_000,
    /** A breath cycle is 3-5 s and snores sit inside it, so pauses up to this long keep one episode. */
    val mergeGapMs: Long = 6_000,
    val minEventMs: Long = 3_000,
    /** Frames actually active must add up to this much, so sparse noise does not become an episode. */
    val minActiveMs: Long = 1_500,
    /** Audio kept per clip beyond the pre-roll; the event's duration is still recorded in full. */
    val maxClipMs: Int = 60_000,
    val classifyEveryMs: Long = 1_000,
) {
    companion object {
        /** Minimum confidence to show as „pewne” in the UI. Does not affect whether an episode is saved. */
        const val MIN_CONFIDENCE = 0.3f
    }
}

/**
 * One snoring episode with the audio around it. Levels are dBFS of the 100-2000 Hz band; mapping
 * them to the dB SPL scale shown in the UI needs per-device calibration and happens later.
 */
class DetectedEvent(
    val startMs: Long,
    val durationMs: Long,
    val peakDb: Float,
    val avgDb: Float,
    val confidence: Float,
    val clipStartMs: Long,
    val pcm: ShortArray,
    /** Regularity of the bursts inside the episode, 0..1; see [BurstRhythm]. */
    val rhythmScore: Float = 0f,
    /** The classifier's best score for this episode, or null when no classifier was installed. */
    val classifierScore: Float? = null,
    /** Windows in which "Snoring" beat "Breathing", and windows in which either was clearly heard. */
    val snoreWins: Int? = null,
    val voicedWindows: Int? = null,
) {
    /** True when either the model or the rhythm is convincing; the audio is kept either way. */
    val isConfident: Boolean get() = DetectionQuality.isConfident(classifierScore, rhythmScore)
}

/** What the gate saw since the last [DetectionPipeline.takeDiagnostics]; for tuning thresholds. */
data class GateDiagnostics(
    val peakDb: Float,
    val lowBandRatioAtPeak: Float,
    val activeFrames: Int,
    val frames: Int,
    val noiseFloorDb: Float,
)

/**
 * Audio in, snoring events out: cheap gate on every frame, optional classifier only while an
 * episode is open, clip audio kept in memory and handed over once the episode ends.
 * Not thread-safe: call [feed] and [finish] from one thread.
 */
class DetectionPipeline(
    private val config: DetectionConfig = DetectionConfig(),
    private val classifier: SnoreClassifier? = null,
    private val startEpochMs: Long = 0L,
    private val onEvent: (DetectedEvent) -> Unit,
) {
    private val gate = EnergyGate(config.gate)
    private val segmenter = SnoreSegmenter(config.mergeGapMs, config.minEventMs, config.minActiveMs, maxEventMs = config.maxClipMs.toLong())
    private val sampleRate = config.gate.sampleRate
    private val frameSamples = config.gate.frameSamples
    private val frame = ShortArray(frameSamples)
    private var frameFill = 0
    private var samplesProcessed = 0L

    private val ring = PreRollBuffer(
        maxOf(sampleRate * config.preRollMs / 1000 + frameSamples, classifier?.windowSamples ?: 0),
    )
    private val maxClipSamples = sampleRate * (config.preRollMs + config.maxClipMs) / 1000

    private var clip = ShortArray(0)
    private var clipSize = 0
    private var clipStartMs = 0L

    private var lastClassifyMs = 0L
    private var scoreMax = 0f
    private var previousActive = false

    /**
     * Set by the caller before each [feed]: someone is using this phone (screen on and unlocked,
     * media playing or a call). Sounds then come from the phone itself or from a person who is
     * awake, e.g. scrolling videos, so an episode that overlaps such a moment is dropped and the
     * model is not even run.
     */
    var phoneInUse: Boolean = false
    private var episodeTouchedUse = false
    private var episodeFrames = 0
    private var episodeUseFrames = 0

    /** Every episode the gate closed, kept or dropped, with the decision. For the night's diagnostics. */
    var onJudged: ((JudgedEpisode) -> Unit)? = null

    /** A burst the gate opened that was too short or too sparse to be an episode. */
    var onTooShort: (() -> Unit)? = null

    /** Hand the audio of dropped episodes to [onJudged] too, for a night in diagnostic mode. */
    var keepDroppedAudio = false

    /** Episodes the gate caught but the model ruled out; nothing of them is saved. For diagnostics. */
    var droppedEpisodes = 0
        private set
    var lastDropReason: String? = null
        private set
    private var awakeMax = 0f
    private var voicedWindows = 0
    private var snoreWins = 0
    /** Best probability per class over the episode's windows, for the diagnostics. */
    private val classMax = HashMap<String, Float>()
    private var scoreCount = 0

    private var diagPeak = Float.NEGATIVE_INFINITY
    private var diagRatio = 0f
    private var diagActive = 0
    private var diagFrames = 0

    /** Summary of the gate's view since the previous call, then resets it. */
    fun takeDiagnostics(): GateDiagnostics {
        val d = GateDiagnostics(diagPeak, diagRatio, diagActive, diagFrames, gate.noiseFloorDb)
        diagPeak = Float.NEGATIVE_INFINITY
        diagRatio = 0f
        diagActive = 0
        diagFrames = 0
        return d
    }

    /** How many times the second stage ran; stays at zero through quiet stretches. */
    var classifierCalls = 0
        private set

    fun feed(samples: ShortArray, length: Int = samples.size) {
        var i = 0
        while (i < length) {
            val take = minOf(frameSamples - frameFill, length - i)
            System.arraycopy(samples, i, frame, frameFill, take)
            frameFill += take
            i += take
            if (frameFill == frameSamples) {
                processFrame()
                frameFill = 0
            }
        }
    }

    /** The latest [samples] of audio for a one-off analysis, or null before that much has been heard. */
    fun latestWindow(samples: Int): ShortArray? = if (ring.size >= samples) ring.latest(samples) else null

    /** Ends listening: emits the episode in progress, if it qualifies. */
    fun finish() {
        close(segmenter.flush())
    }

    private fun timeMs(sampleIndex: Long) = startEpochMs + sampleIndex * 1000L / sampleRate

    private fun processFrame() {
        val frameStartMs = timeMs(samplesProcessed)
        val frameMs = config.gate.frameMs
        val result = gate.process(frame)
        diagFrames++
        if (result.active) diagActive++
        if (result.levelDb > diagPeak) {
            diagPeak = result.levelDb
            diagRatio = result.lowBandRatio
        }
        ring.write(frame)
        samplesProcessed += frameSamples

        val wasOpen = segmenter.isOpen
        val segment = segmenter.onFrame(frameStartMs, frameMs, result.active, result.levelDb)

        if (!wasOpen && segmenter.isOpen) openClip(frameStartMs + frameMs)
        else if (wasOpen) appendToClip()

        if (segmenter.isOpen) {
            episodeFrames++
            if (phoneInUse) {
                episodeTouchedUse = true
                episodeUseFrames++
            }
        }
        if (!phoneInUse) {
            if (result.active && segmenter.isOpen) classifyIfDue(frameStartMs)
            // The last active frame may fall between two cadence points: classify its tail once,
            // so a short snore at the end of a burst is not lost.
            else if (!result.active && previousActive && segmenter.isOpen) classifyTail(frameStartMs)
        }
        previousActive = result.active
        if (wasOpen && !segmenter.isOpen) close(segment)
    }

    private fun openClip(frameEndMs: Long) {
        val snapshot = ring.latest()
        clip = snapshot.copyOf(maxOf(snapshot.size, 1))
        clipSize = snapshot.size
        clipStartMs = frameEndMs - snapshot.size * 1000L / sampleRate
        lastClassifyMs = frameEndMs
        scoreMax = 0f
        awakeMax = 0f
        voicedWindows = 0
        snoreWins = 0
        classMax.clear()
        scoreCount = 0
        episodeTouchedUse = phoneInUse
        episodeFrames = 0
        episodeUseFrames = 0
    }

    private fun appendToClip() {
        if (clipSize + frameSamples > maxClipSamples) return
        if (clipSize + frameSamples > clip.size) clip = clip.copyOf(maxOf(clip.size * 2, clipSize + frameSamples))
        System.arraycopy(frame, 0, clip, clipSize, frameSamples)
        clipSize += frameSamples
    }

    private fun classifyIfDue(frameStartMs: Long) {
        if (frameStartMs - lastClassifyMs < config.classifyEveryMs) return
        classifyNow(frameStartMs)
    }

    /** One extra look at the end of an active stretch, whatever the cadence says. */
    private fun classifyTail(frameStartMs: Long) {
        if (frameStartMs - lastClassifyMs < config.gate.frameMs) return
        classifyNow(frameStartMs)
    }

    private fun classifyNow(frameStartMs: Long) {
        val c = classifier ?: return
        if (ring.size < c.windowSamples) return
        lastClassifyMs = frameStartMs
        val evidence = c.evidence(ring.latest(c.windowSamples))
        classifierCalls++
        scoreCount++
        if (evidence.snoring > scoreMax) scoreMax = evidence.snoring
        if (evidence.awake > awakeMax) awakeMax = evidence.awake
        // Which of snoring and breathing wins this window, when either is clearly there.
        if (maxOf(evidence.snoring, evidence.breathing) >= DetectionConfig.MIN_CONFIDENCE) {
            voicedWindows++
            if (evidence.snoring > evidence.breathing) snoreWins++
        }
        for ((label, p) in c.lastTopClasses) if (p > (classMax[label] ?: 0f)) classMax[label] = p
    }

    private fun close(segment: SnoreSegment?) {
        if (segment != null) {
            // A glance at the phone does not sink a whole minute of snoring: only a substantial share of
            // use does. The windows during use were never classified, so the rest is judged on its own.
            val mostlyInUse = episodeTouchedUse && (scoreCount == 0 || episodeUseFrames >= episodeFrames * PHONE_USE_DROP_SHARE)
            val verdict = if (mostlyInUse) EpisodeVerdict(false, scoreMax, "telefon w użyciu") else EpisodeJudge.judge(
                hasClassifier = classifier != null,
                snoring = if (scoreCount == 0) 0f else scoreMax,
                awake = awakeMax,
                rhythm = segment.rhythm.score,
                snoreShare = if (voicedWindows == 0) null else snoreWins.toFloat() / voicedWindows,
                voicedWindows = if (classifier == null) null else voicedWindows,
            )
            onJudged?.invoke(
                JudgedEpisode(
                    startMs = segment.startMs,
                    durationMs = segment.durationMs,
                    peakDb = segment.peakDb,
                    snoring = if (scoreCount == 0) 0f else scoreMax,
                    awake = awakeMax,
                    rhythm = segment.rhythm.score,
                    windows = scoreCount,
                    kept = verdict.keep,
                    counted = verdict.keep && verdict.confidence >= DetectionConfig.MIN_CONFIDENCE,
                    reason = verdict.reason,
                    pcm = if (!verdict.keep && keepDroppedAudio) clip.copyOf(clipSize) else null,
                    topClasses = classMax.entries.sortedByDescending { it.value }.take(TOP_CLASSES).map { it.key to it.value },
                ),
            )
            if (verdict.keep) {
                onEvent(
                    DetectedEvent(
                        startMs = segment.startMs,
                        durationMs = segment.durationMs,
                        peakDb = segment.peakDb,
                        avgDb = segment.avgDb,
                        confidence = verdict.confidence,
                        clipStartMs = clipStartMs,
                        pcm = clip.copyOf(clipSize),
                        rhythmScore = segment.rhythm.score,
                        classifierScore = if (classifier == null) null else scoreMax,
                        snoreWins = if (classifier == null) null else snoreWins,
                        voicedWindows = if (classifier == null) null else voicedWindows,
                    ),
                )
            } else {
                droppedEpisodes++
                lastDropReason = verdict.reason
            }
        } else {
            onTooShort?.invoke()
        }
        clip = ShortArray(0)
        clipSize = 0
    }
}
