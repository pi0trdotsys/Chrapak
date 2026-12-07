package app.chrapak.detection

import kotlin.math.pow

/**
 * Gain applied to a window before YAMNet. The model's log-mel frontend is not fully level
 * invariant: on real snore recordings scaled down by 40-60 dB its "Snoring" score collapsed to
 * zero, while the same windows lifted back to a comfortable level scored 0.9-1.0 again. Quiet
 * windows are therefore lifted to [TARGET_RMS_DB], but never by more than [MAX_GAIN_DB], and loud
 * ones are left exactly as they are.
 */
object WindowGain {
    /** RMS the model was trained around; far from clipping even for a peaky snore. */
    const val TARGET_RMS_DB = -25f

    /** Enough to bring the quietest window the gate can pass (-65 dBFS) to the target. */
    const val MAX_GAIN_DB = 40f

    fun gainFor(rms: Float): Float {
        if (rms <= 0f) return 1f
        val target = 10.0.pow(TARGET_RMS_DB / 20.0).toFloat()
        return (target / rms).coerceIn(1f, 10.0.pow(MAX_GAIN_DB / 20.0).toFloat())
    }
}
