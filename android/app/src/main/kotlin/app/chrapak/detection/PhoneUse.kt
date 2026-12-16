package app.chrapak.detection

/**
 * Whether someone is using the phone that listens. A screen that is on and unlocked is use, and
 * so is media playback or a call: then the phone's own speaker is the loudest thing near the
 * microphone, and a person listening to it is awake. A short grace after each signal covers the
 * sound that is still playing or the moment between two tracks.
 *
 * Playback only counts while the screen was used within [playbackCountsAfterScreenMs]. Someone who
 * falls asleep with white noise playing is recorded again after that, so a sleep aid does not
 * switch the whole night off, while a video watched in bed is ignored.
 */
class PhoneUse(
    private val screenGraceMs: Long = SCREEN_GRACE_MS,
    private val playbackGraceMs: Long = PLAYBACK_GRACE_MS,
    private val playbackCountsAfterScreenMs: Long = PLAYBACK_COUNTS_AFTER_SCREEN_MS,
) {
    private var lastScreenUseMs = Long.MIN_VALUE / 2
    private var lastPlaybackMs = Long.MIN_VALUE / 2
    private var lastCallMs = Long.MIN_VALUE / 2

    /** Call with the current state; returns true while in use or within the grace after it. */
    fun update(
        nowMs: Long,
        screenOn: Boolean,
        locked: Boolean,
        mediaPlaying: Boolean = false,
        callActive: Boolean = false,
    ): Boolean {
        if (screenOn && !locked) lastScreenUseMs = nowMs
        if (mediaPlaying && nowMs - lastScreenUseMs <= playbackCountsAfterScreenMs) lastPlaybackMs = nowMs
        if (callActive) lastCallMs = nowMs
        reason = when {
            nowMs - lastScreenUseMs <= screenGraceMs -> "ekran"
            nowMs - lastPlaybackMs <= playbackGraceMs -> "odtwarzanie"
            nowMs - lastCallMs <= playbackGraceMs -> "rozmowa"
            else -> null
        }
        return reason != null
    }

    /** Which signal made the last [update] say "in use", or null; for the night's diagnostics. */
    var reason: String? = null
        private set

    companion object {
        const val SCREEN_GRACE_MS = 5_000L
        const val PLAYBACK_GRACE_MS = 10_000L
        const val PLAYBACK_COUNTS_AFTER_SCREEN_MS = 5 * 60_000L
    }
}
