package app.chrapak

import android.app.Application
import android.content.res.Configuration
import app.chrapak.widget.StatusWidget

/** Sets the language before anything runs: a screen, the service, an alarm, the widget or the tile. */
class ChrapakApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLanguage.refresh(this)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        AppLanguage.refresh(this)
        StatusWidget.refresh(this)
    }
}
