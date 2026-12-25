package app.chrapak.tile

import android.os.Looper
import android.service.quicksettings.Tile
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The tile used calls from Android 10 and 14, so on older phones the app crashed when the tile was shown or tapped. */
@RunWith(RobolectricTestRunner::class)
class ChrapakTileServiceTest {
    private val service = Robolectric.buildService(ChrapakTileService::class.java).create().get()

    private fun showAndTapWithoutMicrophonePermission() {
        service.onStartListening()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("Chrapak", service.qsTile.label)
        assertEquals(Tile.STATE_INACTIVE, service.qsTile.state)
        service.onClick()
        service.onStopListening()
    }

    @Test
    @Config(sdk = [28])
    fun `the tile works on Android 9, which has no subtitle`() = showAndTapWithoutMicrophonePermission()

    @Test
    @Config(sdk = [33])
    fun `the tile works on Android 13, which opens the app in the older way`() = showAndTapWithoutMicrophonePermission()
}
