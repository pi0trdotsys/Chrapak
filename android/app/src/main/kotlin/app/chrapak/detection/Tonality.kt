package app.chrapak.detection

import kotlin.math.sqrt

/**
 * How tonal a sound is, 0..1. Snoring is the soft palate vibrating: a low fundamental (roughly
 * 60-300 Hz) with harmonics, so a stretch of it repeats itself one pitch period later. Breathing is
 * air rushing past: noise that does not. For each loud frame this takes the best normalised
 * autocorrelation over pitch lags, then averages the frames: near 1 for a buzz, near 0 for a hiss.
 *
 * A preview for now: shown next to the model's verdict, not used to decide, until the sleeper's own
 * labels show whether it separates snoring from breathing better than the model does.
 */
object Tonality {
    private const val FRAME_MS = 64
    private const val MIN_PITCH_HZ = 60
    private const val MAX_PITCH_HZ = 300

    /** Only frames this far above the clip's median level count: the sound, not the pauses between. */
    private const val LOUD_ABOVE_MEDIAN_DB = 6.0

    fun of(pcm: ShortArray, sampleRate: Int, maxFrames: Int = 200): Float? {
        val n = sampleRate * FRAME_MS / 1000
        if (pcm.size < n * 2) return null
        val frames = (0 until pcm.size / n).map { i -> i * n }
        val energies = frames.map { start -> energy(pcm, start, n) }
        val median = energies.sorted()[energies.size / 2]
        val floor = median * Math.pow(10.0, LOUD_ABOVE_MEDIAN_DB / 10)
        val loud = frames.indices.filter { energies[it] > floor && energies[it] > 0.0 }
        if (loud.isEmpty()) return null
        // Spread the frames over the clip, so long clips cost the same as short ones.
        val step = maxOf(1, loud.size / maxFrames)
        val minLag = sampleRate / MAX_PITCH_HZ
        val maxLag = sampleRate / MIN_PITCH_HZ
        var sum = 0.0
        var count = 0
        for (k in loud.indices step step) {
            val start = frames[loud[k]]
            if (start + n + maxLag > pcm.size) continue
            sum += bestCorrelation(pcm, start, n, minLag, maxLag)
            count++
        }
        return if (count == 0) null else (sum / count).toFloat().coerceIn(0f, 1f)
    }

    private fun energy(x: ShortArray, start: Int, n: Int): Double {
        var e = 0.0
        for (i in start until start + n) e += x[i].toDouble() * x[i]
        return e / n
    }

    /** Best normalised correlation between the frame and itself shifted by a pitch period. */
    private fun bestCorrelation(x: ShortArray, start: Int, n: Int, minLag: Int, maxLag: Int): Double {
        var best = 0.0
        val e0 = energy(x, start, n) * n
        for (lag in minLag..maxLag step 2) {
            var dot = 0.0
            var e1 = 0.0
            for (i in start until start + n) {
                val a = x[i].toDouble()
                val b = x[i + lag].toDouble()
                dot += a * b
                e1 += b * b
            }
            val denom = sqrt(e0 * e1)
            if (denom > 0) best = maxOf(best, dot / denom)
        }
        return best
    }
}
