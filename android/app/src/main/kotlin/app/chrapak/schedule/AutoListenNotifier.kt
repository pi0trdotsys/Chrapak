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
        StandbyProblem.UPDATED -> "Czuwanie wyłączone po aktualizacji" to
            "Aktualizacja Chrapaka zatrzymała czuwanie, a Android pozwala je wznowić dopiero po otwarciu aplikacji. Otwórz Chrapak przed nocą."
        StandbyProblem.REBOOTED -> "Czuwanie wyłączone po restarcie" to
            "Po restarcie telefonu Android pozwala wznowić czuwanie dopiero po otwarciu Chrapaka. Otwórz aplikację przed nocą."
        StandbyProblem.STOPPED_IN_WINDOW -> "Nasłuch nie działa" to
            "System zatrzymał Chrapaka w trakcie nocy, prawdopodobnie przez oszczędzanie baterii. Otwórz aplikację, a nasłuch wróci, i sprawdź wyjątek od oszczędzania baterii w Ustawieniach."
        StandbyProblem.WINDOW_START_FAILED -> "Nasłuch nie wystartował o $startLabel" to
            "Nie udało się włączyć nasłuchu na początku okna. Otwórz Chrapak, aby go uruchomić."
        StandbyProblem.REFUSED -> "Nasłuch nie wystartował" to
            "Android nie pozwolił włączyć mikrofonu w tle. Otwórz Chrapak, aby wznowić czuwanie."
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
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, context.getString(R.string.tile_label), NotificationManager.IMPORTANCE_HIGH))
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
