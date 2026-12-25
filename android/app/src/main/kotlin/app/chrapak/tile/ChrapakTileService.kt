package app.chrapak.tile

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import app.chrapak.service.ListeningService
import app.chrapak.service.ListeningState
import app.chrapak.tr
import app.chrapak.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/** Quick Settings tile: one tap to listen during a nap, one tap to stop. A nap ends by itself after 3 h. */
class ChrapakTileService : TileService() {
    private var scope: CoroutineScope? = null

    override fun onStartListening() {
        val s = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        scope = s
        s.launch { ListeningState.status.collect { render(it.listening) } }
    }

    override fun onStopListening() {
        scope?.cancel()
        scope = null
    }

    override fun onClick() {
        if (ListeningState.status.value.listening) {
            ListeningService.stop(this)
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            // No microphone permission yet: open the app so the user can grant it.
            openApp()
            return
        }
        ListeningService.start(this, maxMs = ListeningService.NAP_MAX_MS)
    }

    @SuppressLint("StartActivityAndCollapseDeprecated") // Only the Intent version exists before Android 14, and only there it works.
    private fun openApp() {
        val app = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, app, PendingIntent.FLAG_IMMUTABLE))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(app)
        }
    }

    private fun render(listening: Boolean) {
        val tile = qsTile ?: return
        tile.state = if (listening) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Chrapak"
        val subtitle = if (listening) tr("Nasłuch aktywny", "Listening") else tr("Drzemka", "Nap")
        // Android 8 and 9 have no second line on a tile; its state shows by color alone.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tile.subtitle = subtitle
        tile.updateTile()
    }
}
