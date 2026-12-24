package app.chrapak.schedule

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.chrapak.R
import app.chrapak.data.SessionLog
import app.chrapak.service.ListeningState
import app.chrapak.tr
import app.chrapak.ui.MainActivity

/** Why standby or listening is not running, each with the wording that is true for it. */
enum class StandbyProblem {
    /** The app was updated: Android stops its services and will not let them start again unseen. */
    UPDATED,

    /** The phone restarted; same as above. */
    REBOOTED,

    /** Standby was running and is gone during the window: the system stopped the app. */
    STOPPED_IN_WINDOW,

    /** The window's start alarm came, but the listening service could not be started. */
    WINDOW_START_FAILED,

    /** Android refused to put the microphone service in the foreground from the background. */
    REFUSED,
}

/**
 * "Automatic listening is not running, open the app": one notification, with a reason that is true.
 * It is not shown while standby is running (an update followed at once by opening the app used to
 * raise it falsely), and it is taken away as soon as standby is back.
 */
object AutoListenNotifier {
    private const val CHANNEL_ID = "alerts"
    private const val NOTIFICATION_ID = 2

    /** Title and text for each problem; [startLabel] is the window start, e.g. "00:30". Pure for tests. */
    fun texts(problem: StandbyProblem, startLabel: String): Pair<String, String> = when (problem) {
        StandbyProblem.UPDATED -> tr("Czuwanie wyłączone po aktualizacji", "Standby is off after an update") to
            tr("Aktualizacja Chrapaka zatrzymała czuwanie, a Android pozwala je wznowić dopiero po otwarciu aplikacji. Otwórz Chrapak przed nocą.", "The update stopped standby, and Android lets it resume only once you open the app. Open Chrapak before the night.")
        StandbyProblem.REBOOTED -> tr("Czuwanie wyłączone po restarcie", "Standby is off after a restart") to
            tr("Po restarcie telefonu Android pozwala wznowić czuwanie dopiero po otwarciu Chrapaka. Otwórz aplikację przed nocą.", "After a restart Android lets standby resume only once you open Chrapak. Open the app before the night.")
        StandbyProblem.STOPPED_IN_WINDOW -> tr("Nasłuch nie działa", "Listening is not running") to
            tr("System zatrzymał Chrapaka w trakcie nocy, prawdopodobnie przez oszczędzanie baterii. Otwórz aplikację, a nasłuch wróci, i sprawdź wyjątek od oszczędzania baterii w Ustawieniach.", "The system stopped Chrapak during the night, probably to save battery. Open the app to resume listening, and check the battery saving exemption in Settings.")
        StandbyProblem.WINDOW_START_FAILED -> tr("Nasłuch nie wystartował o $startLabel", "Listening did not start at $startLabel") to
            tr("Nie udało się włączyć nasłuchu na początku okna. Otwórz Chrapak, aby go uruchomić.", "Listening could not be started on schedule. Open Chrapak to start it.")
        StandbyProblem.REFUSED -> tr("Nasłuch nie wystartował", "Listening did not start") to
            tr("Android nie pozwolił włączyć mikrofonu w tle. Otwórz Chrapak, aby wznowić czuwanie.", "Android did not allow the microphone in the background. Open Chrapak to resume standby.")
    }

    /** Whether a problem is worth telling: not when standby is already running again. */
    fun shouldNotify(problem: StandbyProblem, standbyRunning: Boolean): Boolean =
        problem == StandbyProblem.REFUSED || !standbyRunning

    fun notifyNotStarted(context: Context, problem: StandbyProblem) {
        if (!shouldNotify(problem, ListeningState.status.value.armed)) return
        SessionLog.append(context.filesDir, System.currentTimeMillis(), SessionLog.ALERT, problem.name)
        val start = AutoListenPrefs.startMin(context).let { "%02d:%02d".format(it / 60, it % 60) }
        val (title, text) = texts(problem, start)
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Chrapak", NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        manager.notify(
            NOTIFICATION_ID,
            Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_chrapak)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build(),
        )
    }

    /** Standby is back: the alert no longer holds. */
    fun cancel(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }
}
