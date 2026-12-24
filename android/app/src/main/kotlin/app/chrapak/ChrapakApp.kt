package app.chrapak

import android.app.Application
import android.content.res.Configuration
import app.chrapak.service.ListeningState
import app.chrapak.update.AppUpdater
import app.chrapak.widget.StatusWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Sets the language, and keeps updates away from recordings, before anything runs: a screen, the service, an alarm, the widget or the tile. */
class ChrapakApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLanguage.refresh(this)
        keepUpdatesAwayFromRecordings()
    }

    /**
     * Installing an update stops the app, so nothing is offered, announced or installed while a night is being recorded.
     * It starts with the process, not with a screen: the schedule, a notification or the tile can start a recording
     * when nobody opens the app.
     */
    private fun keepUpdatesAwayFromRecordings() {
        CoroutineScope(Dispatchers.Main.immediate).launch {
            ListeningState.status.map { it.listening }.distinctUntilChanged().collect { AppUpdater.setBusy(it) }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        AppLanguage.refresh(this)
        StatusWidget.refresh(this)
    }
}
