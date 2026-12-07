package app.chrapak.detection

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneUseTest {
    @Test
    fun `screen on and unlocked is use, with a short grace after`() {
        val use = PhoneUse(screenGraceMs = 5_000)
        assertFalse(use.update(0, screenOn = false, locked = true))
        assertTrue(use.update(1_000, screenOn = true, locked = false))
        assertTrue(use.update(5_000, screenOn = false, locked = true)) // still within the grace
        assertFalse(use.update(6_001, screenOn = false, locked = true))
    }

    @Test
    fun `a lit lock screen, like checking the time, is not use`() {
        val use = PhoneUse()
        assertFalse(use.update(0, screenOn = true, locked = true))
    }

    @Test
    fun `media playing after the screen goes off is use, with its own grace`() {
        val use = PhoneUse(screenGraceMs = 5_000, playbackGraceMs = 10_000)
        assertTrue(use.update(0, screenOn = true, locked = false))
        // The screen is dark but something is still playing: the speaker is the phone's.
        assertTrue(use.update(7_000, screenOn = false, locked = true, mediaPlaying = true))
        assertTrue(use.update(17_000, screenOn = false, locked = true)) // 10 s after playback stopped
        assertFalse(use.update(17_500, screenOn = false, locked = true))
    }

    @Test
    fun `media that starts long after the screen was used does not count`() {
        val use = PhoneUse(playbackCountsAfterScreenMs = 60_000)
        assertTrue(use.update(0, screenOn = true, locked = false))
        assertFalse(use.update(61_000, screenOn = false, locked = true, mediaPlaying = true))
    }

    @Test
    fun `all-night playback stops counting a while after the screen was last used`() {
        // White noise falls asleep with: it must not switch the whole night off.
        val use = PhoneUse(playbackCountsAfterScreenMs = 300_000)
        assertTrue(use.update(0, screenOn = true, locked = false))
        assertTrue(use.update(300_000, screenOn = false, locked = true, mediaPlaying = true))
        assertTrue(use.update(310_000, screenOn = false, locked = true, mediaPlaying = true)) // grace
        assertFalse(use.update(311_000, screenOn = false, locked = true, mediaPlaying = true))
    }

    @Test
    fun `a call with the screen off is use`() {
        val use = PhoneUse()
        assertTrue(use.update(0, screenOn = false, locked = true, callActive = true))
        assertTrue(use.update(5_000, screenOn = false, locked = true)) // within the grace
        assertFalse(use.update(16_000, screenOn = false, locked = true))
    }
}
