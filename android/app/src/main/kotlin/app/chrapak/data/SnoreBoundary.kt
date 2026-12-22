package app.chrapak.data

import android.content.Context
import kotlin.math.abs

/**
 * The line between loud breathing and snoring: the share of an episode's voiced windows in which
 * "Snoring" must beat "Breathing". It starts at [DEFAULT_SHARE] and follows the sleeper's own
 * labels once there are enough of them (see [fit]).
 */
object SnoreBoundary {
    /** Checked on the night of 17.12: 52 of 53 breathing episodes stay below it. */
    const val DEFAULT_SHARE = 0.6f

    /** Labels needed before the boundary follows them instead of the default. */
    const val MIN_LABELS = 3

    /** The boundary in force; read wherever an episode's kind is decided. */
    @Volatile
    var share: Float = DEFAULT_SHARE

    /** Why the boundary is where it is, for the settings screen. */
    data class Fit(val share: Float, val snoringLabels: Int, val breathingLabels: Int, val misfits: Int, val fromLabels: Boolean)

    /**
     * Picks the boundary that agrees with the most labels: snoring labels need a share at or above
     * it, breathing labels below. Among equally good boundaries the one closest to the default wins,
     * so a few labels move it only as far as they must. Labels without a share (older recordings)
     * are ignored.
     */
    fun fit(labelled: List<Pair<Float, Boolean>>): Fit {
        val snoring = labelled.count { it.second }
        val breathing = labelled.size - snoring
        if (labelled.size < MIN_LABELS) return Fit(DEFAULT_SHARE, snoring, breathing, misfits(labelled, DEFAULT_SHARE), fromLabels = false)
        val candidates = (4..19).map { it * 0.05f } // 0.20 .. 0.95
        val best = candidates.minWith(compareBy<Float> { misfits(labelled, it) }.thenBy { abs(it - DEFAULT_SHARE) })
        return Fit(best, snoring, breathing, misfits(labelled, best), fromLabels = true)
    }

    private fun misfits(labelled: List<Pair<Float, Boolean>>, boundary: Float) =
        labelled.count { (share, isSnoring) -> if (isSnoring) share < boundary - 1e-4f else share >= boundary - 1e-4f }

    private const val FILE = "boundary"
    private const val KEY = "snore_share"

    fun load(context: Context) {
        share = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).getFloat(KEY, DEFAULT_SHARE)
    }

    fun save(context: Context, value: Float) {
        share = value
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putFloat(KEY, value).apply()
    }
}
