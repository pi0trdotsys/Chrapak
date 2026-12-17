package app.chrapak.data

import app.chrapak.detection.Tonality
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class SnoreBoundaryTest {
    @After
    fun reset() {
        SnoreBoundary.share = SnoreBoundary.DEFAULT_SHARE
    }

    private fun event(wins: Int?, voiced: Int?, confidence: Float = 1f, label: String? = null, falsePositive: Boolean = false) =
        SnoreEventEntity("e", "n", 0, 60_000, -60f, -70f, confidence, null, falsePositive = falsePositive, snoreWins = wins, voicedWindows = voiced, userLabel = label)

    @Test
    fun `an episode lands on the side of the boundary its windows say`() {
        assertEquals(EpisodeKind.BREATHING, event(3, 12).kind)
        assertEquals(EpisodeKind.SNORING, event(9, 12).kind)
        assertEquals(EpisodeKind.UNCERTAIN, event(9, 12, confidence = 0.2f).kind)
        // Older recordings have no windows counted: their best score decides, as before.
        assertEquals(EpisodeKind.SNORING, event(null, null).kind)
        assertEquals(EpisodeKind.FALSE_ALARM, event(9, 12, falsePositive = true).kind)
    }

    @Test
    fun `the sleeper's label wins over the model`() {
        assertEquals(EpisodeKind.SNORING, event(1, 12, label = LABEL_SNORING).kind)
        assertEquals(EpisodeKind.BREATHING, event(12, 12, label = LABEL_BREATHING).kind)
    }

    @Test
    fun `a new boundary applies to old episodes at once`() {
        val e = event(6, 12) // 50%
        assertTrue(e.isBreathing)
        SnoreBoundary.share = 0.45f
        assertTrue(e.isSnoring)
    }

    @Test
    fun `too few labels keep the default`() {
        val fit = SnoreBoundary.fit(listOf(0.3f to true, 0.2f to false))
        assertFalse(fit.fromLabels)
        assertEquals(SnoreBoundary.DEFAULT_SHARE, fit.share, 0f)
    }

    @Test
    fun `the boundary moves just far enough to agree with the labels`() {
        // The sleeper says 0.45 and 0.5 were snoring, 0.2 and 0.3 breathing.
        val fit = SnoreBoundary.fit(listOf(0.45f to true, 0.5f to true, 0.2f to false, 0.3f to false))
        assertTrue(fit.fromLabels)
        assertEquals(0, fit.misfits)
        assertEquals(0.45f, fit.share, 0.001f)
    }

    @Test
    fun `labels that agree with the default leave it alone`() {
        val fit = SnoreBoundary.fit(listOf(0.9f to true, 0.2f to false, 0.1f to false))
        assertEquals(SnoreBoundary.DEFAULT_SHARE, fit.share, 0.001f)
    }

    @Test
    fun `labels that cannot be separated are counted as misfits`() {
        // Snoring at 30% and 50%, breathing at 40% and 60%: any line gets two of them wrong.
        val fit = SnoreBoundary.fit(listOf(0.3f to true, 0.4f to false, 0.5f to true, 0.6f to false))
        assertEquals(2, fit.misfits)
    }

    @Test
    fun `a buzz is tonal, a hiss is not`() {
        val rate = 16_000
        // A snore-like buzz: 110 Hz with harmonics, swelling and fading every 4 s.
        val buzz = ShortArray(rate * 8) { i ->
            val t = i.toDouble() / rate
            val swell = (0.5 + 0.5 * sin(2 * PI * t / 4)).let { it * it }
            (swell * 6000 * (sin(2 * PI * 110 * t) + 0.5 * sin(2 * PI * 220 * t) + 0.3 * sin(2 * PI * 330 * t))).toInt().toShort()
        }
        val random = Random(7)
        val hiss = ShortArray(rate * 8) { i ->
            val t = i.toDouble() / rate
            val swell = (0.5 + 0.5 * sin(2 * PI * t / 4)).let { it * it }
            (swell * 6000 * (random.nextDouble() * 2 - 1)).toInt().toShort()
        }
        val tonalBuzz = Tonality.of(buzz, rate)!!
        val tonalHiss = Tonality.of(hiss, rate)!!
        assertTrue("buzz $tonalBuzz", tonalBuzz > 0.8f)
        assertTrue("hiss $tonalHiss", tonalHiss < 0.4f)
    }
}
