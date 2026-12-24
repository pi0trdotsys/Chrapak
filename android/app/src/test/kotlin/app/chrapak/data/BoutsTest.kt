package app.chrapak.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BoutsTest {
    private val s = 1_000L
    private fun piece(id: String, start: Long, wins: Int, voiced: Int, confidence: Float = 1f) =
        SnoreEventEntity(id, "n", start * s, 60 * s, -60f, -66f, confidence, null, snoreWins = wins, voicedWindows = voiced)

    @Test
    fun `a stretch is judged as a whole, not piece by piece`() {
        // Like 23.12: one continuous stretch whose pieces wobble around the 60% line.
        val pieces = listOf(piece("a", 0, 45, 47), piece("b", 61, 36, 72), piece("c", 122, 25, 58), piece("d", 183, 39, 56))
        val totals = boutTotals(pieces)
        assertEquals(145 to 233, totals["b"])
        val judged = pieces.map { it.copy(boutWins = totals[it.id]?.first, boutVoiced = totals[it.id]?.second) }
        // 145/233 = 62%: every piece is snoring, also "b" (50%) and "c" (43%) on their own.
        judged.forEach { assertEquals(it.id, EpisodeKind.SNORING, it.kind) }
        assertEquals(EpisodeKind.BREATHING, pieces[2].kind) // without the stretch, "c" alone was breathing
    }

    @Test
    fun `a pause longer than the gap starts a new stretch`() {
        val totals = boutTotals(listOf(piece("a", 0, 50, 60), piece("b", 600, 10, 60)))
        assertEquals(50 to 60, totals["a"])
        assertEquals(10 to 60, totals["b"])
    }

    @Test
    fun `quiet pieces are not part of a stretch`() {
        val totals = boutTotals(listOf(piece("a", 0, 50, 60), piece("weak", 61, 0, 0, confidence = 0.2f)))
        assertNull(totals["weak"])
    }

    @Test
    fun `a label on a piece still wins over its stretch`() {
        val p = piece("a", 0, 50, 60).copy(boutWins = 10, boutVoiced = 100, userLabel = LABEL_SNORING)
        assertEquals(EpisodeKind.SNORING, p.kind)
    }
}
