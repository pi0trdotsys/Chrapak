package app.chrapak.schedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoListenNotifierTest {
    @Test
    fun `only a real refusal blames Android for the microphone`() {
        StandbyProblem.entries.forEach { problem ->
            val (_, text) = AutoListenNotifier.texts(problem, "00:30")
            assertEquals(problem.name, problem == StandbyProblem.REFUSED, text.contains("nie pozwolił włączyć mikrofonu"))
        }
    }

    @Test
    fun `an update and a restart say so`() {
        assertEquals("Czuwanie wyłączone po aktualizacji", AutoListenNotifier.texts(StandbyProblem.UPDATED, "00:30").first)
        assertEquals("Czuwanie wyłączone po restarcie", AutoListenNotifier.texts(StandbyProblem.REBOOTED, "00:30").first)
        assertEquals("Nasłuch nie wystartował o 00:30", AutoListenNotifier.texts(StandbyProblem.WINDOW_START_FAILED, "00:30").first)
    }

    @Test
    fun `nothing is said while standby is already running`() {
        // An update followed at once by opening the app used to raise the alert anyway.
        assertFalse(AutoListenNotifier.shouldNotify(StandbyProblem.UPDATED, standbyRunning = true))
        assertTrue(AutoListenNotifier.shouldNotify(StandbyProblem.UPDATED, standbyRunning = false))
        // A refusal comes from the service itself while it is trying to start: always worth saying.
        assertTrue(AutoListenNotifier.shouldNotify(StandbyProblem.REFUSED, standbyRunning = true))
    }
}
