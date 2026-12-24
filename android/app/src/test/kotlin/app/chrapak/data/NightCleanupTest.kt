package app.chrapak.data

import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What stays and what goes once a night is over. */
class NightCleanupTest {
    private val s = 1_000L
    private val day = 24 * 60 * 60_000L
    private val noFiles = File("/nonexistent")

    private fun piece(id: String, start: Long, wins: Int?, voiced: Int?, confidence: Float = 1f, durationS: Long = 60) =
        SnoreEventEntity(id, "n", start * s, durationS * s, -60f, -66f, confidence, "clips/$id.wav", snoreWins = wins, voicedWindows = voiced)

    @Test
    fun `an old uncertain episode goes even when the model was loud but brief`() = runBlocking {
        val events = FakeEvents(listOf(piece("brief", 0, 2, 2), piece("labelled", 100, 0, 0, 0.1f).copy(userLabel = LABEL_SNORING)))
        pruneUncertain(events, noFiles, 30 * day)
        assertEquals(listOf("labelled"), events.rows.map { it.id }) // a label is the sleeper's work, never thrown away
    }

    @Test
    fun `a night cut short by the system is judged like any other`() = runBlocking {
        val nights = FakeNights(mutableListOf(NightEntity("n", 0, null)))
        val events = FakeEvents(listOf(piece("a", 0, 55, 60), piece("b", 61, 25, 60)))
        closeOrphanedNights(nights, events, noFiles)
        assertEquals(80 to 120, events.rows[1].let { it.boutWins to it.boutVoiced })
        assertEquals(EpisodeKind.SNORING, events.rows[1].kind)
    }

    @Test
    fun `a piece that leaves its stretch is judged on its own again`() = runBlocking {
        val events = FakeEvents(listOf(piece("a", 0, 55, 60), piece("b", 61, 25, 60)))
        harmonizeBouts(events, "n")
        events.setFalsePositive("b", true)
        harmonizeBouts(events, "n")
        assertEquals(55, events.rows[0].boutWins)
        assertNull(events.rows[1].boutWins)
    }

    @Test
    fun `brief pieces inside a snoring stretch survive the limit on uncertain episodes`() = runBlocking {
        val stretch = (0 until 15).map { piece("s$it", it * 6L, 2, 2, 0.4f, durationS = 5) }
        val strays = (0 until 15).map { piece("u$it", 10_000L + it * 600, 1, 1, 0.5f + it * 0.01f, durationS = 5) }
        val events = FakeEvents(stretch + strays)
        judgeNight(events, noFiles, "n")
        assertEquals(15, events.rows.count { it.isSnoring })
        assertEquals((5 until 15).map { "u$it" }, events.rows.filter { it.isUncertain }.map { it.id })
    }

    @Test
    fun `while recording, breathing clips are capped but every piece keeps its row`() = runBlocking {
        val events = FakeEvents((0 until 80).map { piece("b$it", it * 600L, it % 30, 60) } + piece("snoring", 90_000, 60, 60))
        trimBreathingClips(events, noFiles, "n", BREATHING_CLIPS_WHILE_RECORDING)
        assertEquals(81, events.rows.size)
        assertEquals(BREATHING_CLIPS_WHILE_RECORDING, events.rows.count { it.isBreathing && it.clipPath != null })
        assertEquals("clips/snoring.wav", events.rows.last().clipPath)
    }
}
