package app.chrapak.schedule

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.chrapak.R
import app.chrapak.service.ListeningService
import app.chrapak.tr
import app.chrapak.ui.MainActivity

/**
 * What the evening "phone on the charger?" reminder says, and the decision of whether to show it
 * at all. Kept separate so the rules can be tested without a device.
 */
data class PrepDecision(val shouldNotify: Boolean, val reason: String)

object PrepReminderRule {
    /**
     * Decide based on what is known at [nowMs]. The reminder is helpful, never a nag: a user who
     * turned off standby gets no reminder, a user who already is listening does not see one, and a
     * user who already has a night in progress does not get a second one.
     */
    fun decide(
        armed: Boolean,
        scheduleOn: Boolean,
        listening: Boolean,
        charging: Boolean,
        hasNightTonight: Boolean,
        reminderShownAtMs: Long?,
        nowMs: Long,
        /** The user tapped "nie dziś": do not show anything until this moment. */
        skipUntilMs: Long = 0L,
    ): PrepDecision {
        if (!armed || !scheduleOn) return PrepDecision(false, "czuwanie wyłączone")
        if (listening) return PrepDecision(false, "już słucha")
        if (hasNightTonight) return PrepDecision(false, "noc już w toku")
        if (charging) return PrepDecision(false, "telefon na ładowarce")
        if (skipUntilMs > nowMs) return PrepDecision(false, "użytkownik wybrał „nie dziś”")
        // Do not show twice the same evening; the receiver re-arms the alarm after firing.
        if (reminderShownAtMs != null && nowMs - reminderShownAtMs < 6 * 3_600_000L) return PrepDecision(false, "już pokazano")
        return PrepDecision(true, "telefon nie jest na ładowarce, noc się zaraz zacznie")
    }

    /** Minutes between repeats of the charger alert. */
    const val REPEAT_EVERY_MS = 10 * 60_000L

    /**
     * When to sound the alert again, or null when there is nothing left to repeat: every
     * [REPEAT_EVERY_MS] until the window starts, the last one at the start itself.
     */
    fun nextRepeatMs(nowMs: Long, windowStartMs: Long): Long? {
        if (nowMs >= windowStartMs) return null
        return minOf(nowMs + REPEAT_EVERY_MS, windowStartMs)
    }
}

/** Whether the phone is plugged in right now, from the sticky battery broadcast (no receiver is registered). */
fun isCharging(context: Context): Boolean =
    (context.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
        ?.getIntExtra(android.os.BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0

/**
 * The evening charger alert. It is meant to be hard to miss: high importance, the alarm sound (heard
 * even in silent mode), long vibration, and it cannot be swiped away. It sounds again every 10
 * minutes until the window starts, and goes away by itself the moment a charger is plugged in or
 * the user taps tr("Nie dziś", "Not today"). With Do Not Disturb access granted (Settings), it breaks through DND too.
 */
object PrepReminderNotifier {
    internal const val NOTIFICATION_ID = 5
    private const val OLD_CHANNEL_ID = "prep"

    const val ACTION_TURN_ON = "app.chrapak.schedule.PREP_TURN_ON"
    const val ACTION_SKIP = "app.chrapak.schedule.PREP_SKIP"

    /** Channel ids carry the DND state: a channel's bypass flag only takes when it is created. */
    private fun channelId(dnd: Boolean) = if (dnd) "charger_alert_dnd" else "charger_alert"

    fun canBypassDnd(context: Context): Boolean =
        context.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted

    fun isShowing(context: Context): Boolean =
        context.getSystemService(NotificationManager::class.java).activeNotifications.any { it.id == NOTIFICATION_ID }

    fun cancel(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }

    /** Text of the alert, with the battery level when known. Pure for tests. */
    fun text(startLabel: String, batteryPercent: Int?): String =
        tr("Nasłuch zacznie się o $startLabel", "Listening starts at $startLabel") +
            (batteryPercent?.let { tr(", a bateria ma $it%", " and the battery is at $it%") } ?: "") +
            tr(
                ". Podłącz ładowarkę i połóż telefon przy łóżku: bez zasilania system może przerwać nasłuch w nocy.",
                ". Plug in the charger and put the phone by the bed: without power the system may stop listening at night.",
            )

    fun post(context: Context, repeat: Boolean = false) {
        if (NotificationPrefs.prepOff(context)) return
        if (!repeat) PrepReminderPrefs.rememberShown(context, System.currentTimeMillis())
        val startLabel = AutoListenPrefs.startMin(context).let { "%02d:%02d".format(it / 60, it % 60) }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.deleteNotificationChannel(OLD_CHANNEL_ID)
        val dnd = canBypassDnd(context)
        val id = channelId(dnd)
        manager.createNotificationChannel(
            NotificationChannel(id, tr("Ładowarka przed nocą", "Charger before the night"), NotificationManager.IMPORTANCE_HIGH).apply {
                description = tr("Alarm przed nocą, gdy telefon nie jest podłączony do ładowarki.", "An alarm before the night when the phone is not on the charger.")
                setSound(
                    android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM),
                    android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_ALARM).build(),
                )
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 600, 300, 600, 300, 900)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                if (dnd) setBypassDnd(true)
            },
        )
        val open = PendingIntent.getActivity(
            context,
            20,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val skip = PendingIntent.getBroadcast(
            context,
            22,
            Intent(context, PrepReminderReceiver::class.java).setAction(ACTION_SKIP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val body = text(startLabel, batteryPercent(context))
        manager.notify(
            NOTIFICATION_ID,
            Notification.Builder(context, id)
                .setSmallIcon(R.drawable.ic_stat_chrapak)
                .setContentTitle(tr("Podłącz telefon do ładowarki", "Plug in the charger"))
                .setContentText(body)
                .setStyle(Notification.BigTextStyle().bigText(body))
                .setCategory(Notification.CATEGORY_ALARM)
                // The channel's lock-screen setting is the user's; the notification itself can say public.
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setColor(0xFFE2AD5D.toInt())
                .setOngoing(true)
                .setOnlyAlertOnce(false)
                .setContentIntent(open)
                .addAction(0, tr("Nie dziś", "Not today"), skip)
                .build(),
        )
    }

    private fun batteryPercent(context: Context): Int? {
        val battery = context.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
        val level = battery.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1)
        val scale = battery.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1)
        return if (level < 0 || scale <= 0) null else level * 100 / scale
    }
}

/** Receives the "nie dziś" action and remembers it for the evening so the alarm does not re-fire. */
class PrepReminderReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: android.content.Intent) {
        if (intent.action == PrepReminderNotifier.ACTION_SKIP) {
            // Remember both the dismissal and the moment it happened: the rule suppresses the next
            // six hours and the receiver re-arms the alarm for tomorrow anyway.
            PrepReminderPrefs.skipUntilMs(context, System.currentTimeMillis() + 8 * 3_600_000L)
            PrepReminderNotifier.cancel(context)
        }
    }
}

/** When the reminder was last shown, and until when the user asked not to see it again. */
object PrepReminderPrefs {
    private const val FILE = "prep"
    private const val SKIP_UNTIL = "skip_until"
    private const val LAST_SHOWN = "last_shown"

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun skipUntilMs(context: Context): Long = prefs(context).getLong(SKIP_UNTIL, 0L)
    fun skipUntilMs(context: Context, value: Long) = prefs(context).edit().putLong(SKIP_UNTIL, value).apply()

    /** Written each time the notification is actually posted, so it is shown at most once an evening. */
    fun lastShownMs(context: Context): Long = prefs(context).getLong(LAST_SHOWN, 0L)
    fun rememberShown(context: Context, value: Long) = prefs(context).edit().putLong(LAST_SHOWN, value).apply()
}