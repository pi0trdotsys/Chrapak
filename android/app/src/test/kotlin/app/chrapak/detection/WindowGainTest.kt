package app.chrapak.detection

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.log10
import kotlin.math.pow

class WindowGainTest {
    private val target = 10.0.pow(WindowGain.TARGET_RMS_DB / 20.0).toFloat()

    @Test
    fun `a loud window is left untouched`() {
        assertEquals(1f, WindowGain.gainFor(0.5f), 0f)
        assertEquals(1f, WindowGain.gainFor(target), 0f)
    }

    @Test
    fun `a quiet window is lifted to the target level`() {
        val quiet = 0.001f // about -60 dBFS
        assertEquals(target, quiet * WindowGain.gainFor(quiet), 1e-6f)
    }

    @Test
    fun `the lift is capped, and digital silence is not amplified`() {
        assertEquals(10.0.pow(WindowGain.MAX_GAIN_DB / 20.0).toFloat(), WindowGain.gainFor(1e-6f), 1e-3f)
        assertEquals(1f, WindowGain.gainFor(0f), 0f)
    }

    @Test
    fun `a typical quiet snore window still lands near the target`() {
        // -55 dBFS: quiet for a phone lying on the nightstand, but not absurd.
        val rms = 10.0.pow(-55.0 / 20.0).toFloat()
        val after = rms * WindowGain.gainFor(rms)
        assertEquals(WindowGain.TARGET_RMS_DB, 20f * log10(after), 0.01f)
        assertEquals(target, after, 1e-6f)
    }
}
