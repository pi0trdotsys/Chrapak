package app.chrapak.detection

import app.chrapak.data.FakeEvents
import app.chrapak.data.FakeNights
import app.chrapak.data.NightEntity
import app.chrapak.data.SnoreEventEntity
import app.chrapak.data.closeOrphanedNights
import app.chrapak.data.finishNight
import app.chrapak.data.pruneUncertain
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class OrphanedNightsTest {
    private fun event(night: String, start: Long, duration: Long) =
        SnoreEventEntity("$night-$start", night, start, duration, -50f, -60f, 0.5f, null)

    @Test
    fun `open nights end at their last event and trivial ones are dropped`() = runBlocking {
        val nights = FakeNights(
            mutableListOf(
                NightEntity("a", 1_000, null),
                NightEntity("b", 5_000, null), // no events and no duration: a test run, dropped
                NightEntity("c", 9_000, 9_500), // already closed: untouched
            ),
        )
        // The first night has an episode ending at 7.5 s, but a night under a minute with an event is kept.
        val events = FakeEvents(listOf(event("a", 2_000, 3_000), event("a", 7_000, 500)))

        closeOrphanedNights(nights, events, java.io.File("/nonexistent"))

        assertEquals(7_500L, nights.rows.first { it.id == "a" }.sleepEndMs)
        assertEquals(null, nights.rows.firstOrNull { it.id == "b" })
        assertEquals(9_500L, nights.rows.first { it.id == "c" }.sleepEndMs)
    }

    @Test
    fun `a long silent night is kept`() = runBlocking {
        val night = NightEntity("quiet", 0, null)
        val nights = FakeNights(mutableListOf(night))

        finishNight(nights, FakeEvents(emptyList()), night, endMs = 8 * 3_600_000L)

        assertEquals(8 * 3_600_000L, nights.rows.single().sleepEndMs)
    }

    @Test
    fun `a short night with no events is dropped when stopped`() = runBlocking {
        val night = NightEntity("blip", 0, null)
        val nights = FakeNights(mutableListOf(night))

        finishNight(nights, FakeEvents(emptyList()), night, endMs = 20_000)

        assertEquals(0, nights.rows.size)
    }

    @Test
    fun `a guessed nap with no snoring is dropped even when it was long`() = runBlocking {
        val nap = NightEntity("nap", 0, null, tags = app.chrapak.data.NAP_TAG)
        val nights = FakeNights(mutableListOf(nap))

        finishNight(nights, FakeEvents(emptyList()), nap, endMs = 2 * 3_600_000L)

        assertEquals(0, nights.rows.size)
    }

    @Test
    fun `a nap that recorded snoring is kept`() = runBlocking {
        val nap = NightEntity("nap", 0, null, tags = app.chrapak.data.NAP_TAG)
        val nights = FakeNights(mutableListOf(nap))

        finishNight(nights, FakeEvents(listOf(event("nap", 600_000, 20_000))), nap, endMs = 2 * 3_600_000L)

        assertEquals(2 * 3_600_000L, nights.rows.single().sleepEndMs)
    }

    @Test
    fun `old uncertain clips are pruned, kept and confident ones stay`() = runBlocking {
        val day = 24 * 60 * 60_000L
        val now = 30 * day
        fun e(id: String, ageDays: Int, confidence: Float, starred: Boolean = false) =
            SnoreEventEntity(id, "n", now - ageDays * day, 5_000, -50f, -60f, confidence, null, starred = starred)
        val events = FakeEvents(
            listOf(
                e("old-uncertain", 8, 0.1f),
                e("new-uncertain", 2, 0.1f),
                e("old-kept", 8, 0.1f, starred = true),
                e("old-snoring", 8, 0.8f),
            ),
        )
        pruneUncertain(events, java.io.File("/nonexistent"), now)
        assertEquals(listOf("new-uncertain", "old-kept", "old-snoring"), events.rows.map { it.id })
    }

    @Test
    fun `an empty session under ten minutes is dropped, a longer one is kept`() = runBlocking {
        val min = 60_000L
        val short = NightEntity("short", 0, null)
        val long = NightEntity("long", 0, null)
        val nights = FakeNights(mutableListOf(short, long))
        val events = FakeEvents(emptyList())
        finishNight(nights, events, short, 9 * min)
        finishNight(nights, events, long, 11 * min)
        assertEquals(listOf("long"), nights.rows.map { it.id })
    }
}
