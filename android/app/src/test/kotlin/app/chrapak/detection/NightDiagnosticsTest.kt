package app.chrapak.detection

import app.chrapak.ui.report.verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NightDiagnosticsTest {
    private fun episode(snoring: Float, kept: Boolean, counted: Boolean = false, reason: String = "model nie słyszy chrapania", start: Long = 1_000L) =
        JudgedEpisode(start, 5_000, -50f, snoring, 0f, 0f, windows = 4, kept = kept, counted = counted, reason = reason)

    @Test
    fun `counters survive a save and a load`() {
        val d = NightDiagnostics().apply {
            micSource = "UNPROCESSED"
            classifierLoaded = true
            thresholdDb = -74f
            endReason = "koniec okna"
        }
        repeat(3) { d.onChunk(500, inUse = false, GateDiagnostics(-60f, 0f, activeFrames = 2, frames = 15, noiseFloorDb = -92f)) }
        d.onChunk(500, inUse = true, GateDiagnostics(-40f, 0f, 15, 15, -90f))
        d.onEpisode(episode(0.8f, kept = true, counted = true))
        d.onEpisode(episode(0.15f, kept = true))
        d.onEpisode(episode(0.03f, kept = false, start = 7_000))
        d.onEpisode(episode(0.01f, kept = false))
        d.onEpisode(episode(0.0f, kept = false, reason = "telefon w użyciu"))
        d.onTooShort()
        d.clips += DiagnosticClip("7000.wav", 7_000, 5_000, 0.03f, 0f, "model nie słyszy chrapania")

        val p = NightDiagnostics.parse(d.toText())
        assertEquals(2_000L, p.long("listenedMs"))
        assertEquals(500L, p.long("phoneInUseMs"))
        assertEquals(1, p.int("counted"))
        assertEquals(1, p.int("uncertain"))
        assertEquals(1, p.int("tooShort"))
        assertEquals(mapOf("model nie słyszy chrapania" to 2, "telefon w użyciu" to 1), p.dropped)
        assertEquals(0.03f, p.float("bestDroppedSnoring")!!, 0.0001f)
        assertEquals(7_000L, p.long("bestDroppedAtMs"))
        assertEquals(listOf(2, 1, 0, 1, 0, 1), p.scoreBuckets)
        assertEquals("UNPROCESSED", p.string("micSource"))
        assertEquals("koniec okna", p.string("endReason"))
        assertEquals(1, p.clips.size)
        assertEquals("7000.wav", p.clips[0].file)
    }

    @Test
    fun `the verdict names the likely cause`() {
        fun night(build: NightDiagnostics.() -> Unit) = NightDiagnostics.parse(NightDiagnostics().apply { classifierLoaded = true }.apply(build).toText())
        val quiet = night { onChunk(8 * 3_600_000L, false, GateDiagnostics(-90f, 0f, 0, 900_000, -95f)) }
        assertTrue(verdict(quiet), verdict(quiet).startsWith("Próg prawie się nie otwierał"))
        val short = night { onChunk(4 * 60_000L, false, GateDiagnostics(-90f, 0f, 0, 7_500, -95f)); endReason = "zatrzymany" }
        assertTrue(verdict(short), verdict(short).contains("tylko 4 min"))
        val missed = night {
            onChunk(8 * 3_600_000L, false, GateDiagnostics(-60f, 0f, 9_000, 900_000, -90f))
            onEpisode(episode(0.2f, kept = true))
            onEpisode(episode(0.08f, kept = false))
        }
        assertTrue(verdict(missed), verdict(missed).contains("poniżej progu"))
    }

    @Test
    fun `what the model heard in dropped sounds is counted and kept per clip`() {
        val d = NightDiagnostics()
        fun dropped(top: String) = JudgedEpisode(0, 5_000, -50f, 0.01f, 0f, 0f, 3, kept = false, counted = false,
            reason = "model nie słyszy chrapania", topClasses = listOf(top to 0.6f, "Silence" to 0.2f))
        d.onEpisode(dropped("Breathing"))
        d.onEpisode(dropped("Breathing"))
        d.onEpisode(dropped("Mechanical fan"))
        d.clips += DiagnosticClip("1.wav", 1, 5_000, 0.01f, 0f, "model nie słyszy chrapania", listOf("Breathing" to 0.6f, "Snoring" to 0.05f))
        val p = NightDiagnostics.parse(d.toText())
        assertEquals(mapOf("Breathing" to 2, "Mechanical fan" to 1), p.droppedHeard)
        assertEquals(listOf("Breathing" to 0.6f, "Snoring" to 0.05f), p.clips.single().topClasses)
        // A clip line written before classes were kept still loads.
        val old = NightDiagnostics.parse("clip=2.wav|2|5000|0.1|0.0|niepewne\n")
        assertEquals(emptyList<Pair<String, Float>>(), old.clips.single().topClasses)
    }
}
