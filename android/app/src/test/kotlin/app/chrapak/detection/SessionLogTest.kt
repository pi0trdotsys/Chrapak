package app.chrapak.detection

import app.chrapak.data.SessionEntry
import app.chrapak.data.SessionLog
import app.chrapak.service.ListeningService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.nio.file.Files

class SessionLogTest {
    @Test
    fun `lines survive a write and a read`() {
        val dir = Files.createTempDirectory("chrapak").toFile()
        SessionLog.append(dir, 1_000, SessionLog.START, "okno")
        SessionLog.append(dir, 2_000, SessionLog.MIC_ERROR, "błąd | odczytu\nkod -38")
        assertEquals(
            listOf(SessionEntry(1_000, "start", "okno"), SessionEntry(2_000, "mic-error", "błąd / odczytu kod -38")),
            SessionLog.read(dir),
        )
        assertNull(SessionLog.parse("garbage"))
        dir.deleteRecursively()
    }

    @Test
    fun `only interruptions of the night are reported`() {
        val min = 60_000L
        val log = listOf(
            SessionEntry(0, SessionLog.START, "okno"), // the night's own start: not news
            SessionEntry(10 * min, SessionLog.MIC_ERROR, "błąd odczytu mikrofonu (kod -38)"),
            SessionEntry(11 * min, SessionLog.MIC_BACK, "mikrofon wrócił po 60 s"),
            SessionEntry(40 * min, SessionLog.END, "błąd: Mikrofon niedostępny"),
            SessionEntry(45 * min, SessionLog.START, "okno"), // restarted by the watchdog
            SessionEntry(400 * min, SessionLog.END, "koniec okna po 355 min"), // normal end: not news
            SessionEntry(2_000 * min, SessionLog.MIC_ERROR, "another night"),
        )
        val kinds = SessionLog.interruptions(log, 0, 401 * min).map { it.atMs / min }
        assertEquals(listOf(10L, 11L, 40L, 45L), kinds)
    }

    @Test
    fun `retries back off up to thirty seconds`() {
        assertEquals(listOf(500L, 1_000L, 2_000L, 4_000L, 8_000L, 16_000L, 30_000L, 30_000L),
            (1..8).map { ListeningService.micRetryDelayMs(it) })
    }
}
