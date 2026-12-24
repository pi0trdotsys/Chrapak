package app.chrapak.schedule

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.chrapak.R
import app.chrapak.counted
import app.chrapak.data.NightEntity
import app.chrapak.data.isNap
import app.chrapak.report.NightReport
import app.chrapak.report.NightStats
import app.chrapak.tr
import app.chrapak.ui.EXTRA_OPEN_RECORDINGS
import app.chrapak.ui.EXTRA_OPEN_REPORT
import app.chrapak.ui.MainActivity
import app.chrapak.ui.durationLabel
import app.chrapak.ui.plural
import app.chrapak.ui.timeLabel

/**
 * What the night was like, as a notification. At the end of the window it arrives silently, since
 * the sleeper may still be asleep; the first time the phone is unlocked after that it is shown
 * again as a banner (see [postOnWake]), so it is seen when there is someone to read it.
 */
object SummaryNotifier {
    /** New id: a channel's importance cannot change once created, and the old one made a sound. */
    private const val CHANNEL_ID = "night_summary"
    private const val OLD_CHANNEL_ID = "summary"
    /** The banner on waking: high importance so it pops up, but no sound or vibration. */
    private const val WAKE_CHANNEL_ID = "night_summary_wake"
    private const val NOTIFICATION_ID = 3

    /** How long after the night the summary still pops up on the first unlock. */
    private const val WAKE_WINDOW_MS = 12 * 3_600_000L

    /** Short sessions with no snoring say nothing worth a notification. */
    fun shouldPost(night: NightEntity, stats: NightStats): Boolean =
        stats.count > 0 || stats.nightMs >= 30 * 60_000L

    fun title(night: NightEntity, stats: NightStats, nap: Boolean, endMs: Long): String {
        val span = (if (nap) tr("Drzemka", "Nap") else tr("Noc", "Night")) + " ${timeLabel(night.sleepStartMs)}–${timeLabel(endMs)}"
        return if (stats.tooShort || stats.count == 0) span else "$span · ${stats.score}/100"
    }

    /** [previous] is the last scored night before this one, for a "better / worse" note; null skips it. */
    fun text(stats: NightStats, previous: NightStats? = null, nap: Boolean = false): String {
        val of = if (nap) tr("drzemki", "nap") else tr("nocy", "night")
        if (stats.count == 0) {
            val quiet = if (nap) tr("W tej drzemce nie wykryłem chrapania.", "I heard no snoring in this nap.") else tr("W tej nocy nie wykryłem chrapania.", "I heard no snoring this night.")
            return quiet + suspectNote(stats)
        }
        val parts = mutableListOf(
            tr("Chrapanie ${durationLabel(stats.snoringMs)} (${stats.percent}% $of)", "Snoring ${durationLabel(stats.snoringMs)} (${stats.percent}% of the $of)"),
            tr("${stats.count} ${plural(stats.count, "epizod", "epizody", "epizodów")}", counted(stats.count, "episode", "episodes")),
        )
        stats.longest?.let { parts += tr("najdłuższy ${durationLabel(it.durationMs)} o ${timeLabel(it.startMs)}", "longest ${durationLabel(it.durationMs)} at ${timeLabel(it.startMs)}") }
        val head = parts.joinToString(" · ") + "."
        val label = if (stats.tooShort) "" else tr(" ${NightReport.scoreLabel(stats.score)} chrapanie.", " ${NightReport.scoreLabel(stats.score)} snoring.")
        return head + label + comparison(stats, previous) + suspectNote(stats)
    }

    /** One sentence against the previous scored night, only when both have a score. */
    fun comparison(stats: NightStats, previous: NightStats?): String {
        if (previous == null || stats.tooShort || previous.tooShort) return ""
        val diff = stats.score - previous.score
        return when {
            diff <= -10 -> tr(" Lepiej niż poprzednio (${previous.score}/100).", " Better than last time (${previous.score}/100).")
            diff >= 10 -> tr(" Gorzej niż poprzednio (${previous.score}/100).", " Worse than last time (${previous.score}/100).")
            else -> tr(" Podobnie jak poprzednio (${previous.score}/100).", " About the same as last time (${previous.score}/100).")
        }
    }

    /**
     * The night, line by line, for the expanded notification: how much snoring and how it was spread,
     * the worst hour, the longest stretch, loud breathing apart, the score against the night before.
     */
    fun lines(stats: NightStats, events: List<app.chrapak.data.SnoreEventEntity>, previous: NightStats? = null, nap: Boolean = false): List<String> {
        val of = if (nap) tr("drzemki", "nap") else tr("nocy", "night")
        val out = mutableListOf<String>()
        if (stats.count == 0) {
            out += if (nap) tr("Bez chrapania w tej drzemce.", "No snoring in this nap.") else tr("Bez chrapania tej nocy.", "No snoring this night.")
        } else {
            out += tr(
                "Chrapanie: ${durationLabel(stats.snoringMs)} (${stats.percent}% $of), ${stats.count} ${plural(stats.count, "epizod", "epizody", "epizodów")}",
                "Snoring: ${durationLabel(stats.snoringMs)} (${stats.percent}% of the $of), ${counted(stats.count, "episode", "episodes")}",
            )
            NightReport.busiestHour(events)?.let { (hourStart, ms) ->
                out += tr("Najwięcej: ${timeLabel(hourStart)}–${timeLabel(hourStart + 3_600_000L)} (${durationLabel(ms)})", "Most: ${timeLabel(hourStart)}–${timeLabel(hourStart + 3_600_000L)} (${durationLabel(ms)})")
            }
            stats.longest?.let { out += tr("Najdłuższy epizod: ${durationLabel(it.durationMs)} od ${timeLabel(it.startMs)}", "Longest episode: ${durationLabel(it.durationMs)} from ${timeLabel(it.startMs)}") }
            stats.peakDb?.let { out += tr("Najgłośniej: ${it.toInt()} dBFS", "Loudest: ${it.toInt()} dBFS") }
        }
        if (stats.breathingMs > 0) out += tr("Głośny oddech: ${durationLabel(stats.breathingMs)} (nie liczy się do wyniku)", "Loud breathing: ${durationLabel(stats.breathingMs)} (does not count towards the score)")
        if (!stats.tooShort && stats.count > 0) {
            out += tr("Wynik ${stats.score}/100, ${NightReport.scoreLabel(stats.score).lowercase()} chrapanie.", "Score ${stats.score}/100, ${NightReport.scoreLabel(stats.score).lowercase()} snoring.") + comparison(stats, previous)
        }
        if (stats.suspectCount > 0) out += suspectNote(stats).trim()
        return out
    }

    private fun suspectNote(stats: NightStats) =
        if (stats.suspectCount > 0) tr(
            " ${stats.suspectCount} ${plural(stats.suspectCount, "nagranie", "nagrania", "nagrań")} do sprawdzenia.",
            " ${counted(stats.suspectCount, "clip", "clips")} to check.",
        ) else ""

    /**
     * Posts the summary silently and remembers the night, so the first unlock shows it as a banner.
     * [events] are the night's episodes, for the hour with the most snoring.
     */
    fun post(context: Context, night: NightEntity, stats: NightStats, nap: Boolean, previous: NightStats? = null, events: List<app.chrapak.data.SnoreEventEntity> = emptyList()) {
        if (!AutoListenPrefs.summaryOn(context) || !shouldPost(night, stats)) return
        notify(context, night, stats, nap, previous, events, banner = false)
        context.getSharedPreferences(PENDING_FILE, Context.MODE_PRIVATE).edit()
            .putString(PENDING_NIGHT, night.id).putLong(PENDING_AT, System.currentTimeMillis()).apply()
    }

    /**
     * Called when the phone is unlocked: if a summary is waiting from the last few hours, show it
     * again as a banner, once.
     */
    suspend fun postOnWake(context: Context) {
        val prefs = context.getSharedPreferences(PENDING_FILE, Context.MODE_PRIVATE)
        val nightId = prefs.getString(PENDING_NIGHT, null) ?: return
        val at = prefs.getLong(PENDING_AT, 0L)
        prefs.edit().remove(PENDING_NIGHT).remove(PENDING_AT).apply()
        if (System.currentTimeMillis() - at > WAKE_WINDOW_MS || !AutoListenPrefs.summaryOn(context)) return
        val db = app.chrapak.data.ChrapakDatabase.get(context)
        val nights = db.nights().all()
        val night = nights.firstOrNull { it.id == nightId } ?: return
        val events = db.events().forNight(night.id)
        val stats = NightReport.stats(night, events)
        val nap = night.isNap()
        val previous = nights.asSequence()
            .filter { it.id != night.id && it.sleepEndMs != null && it.sleepStartMs < night.sleepStartMs && it.isNap() == nap }
            .toList()
            .firstNotNullOfOrNull { n -> NightReport.stats(n, db.events().forNight(n.id)).takeIf { !it.tooShort } }
        notify(context, night, stats, nap, previous, events, banner = true)
    }

    private fun notify(
        context: Context,
        night: NightEntity,
        stats: NightStats,
        nap: Boolean,
        previous: NightStats?,
        events: List<app.chrapak.data.SnoreEventEntity>,
        banner: Boolean,
    ) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.deleteNotificationChannel(OLD_CHANNEL_ID)
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, tr("Podsumowanie nocy", "Night summary"), NotificationManager.IMPORTANCE_LOW))
        manager.createNotificationChannel(
            NotificationChannel(WAKE_CHANNEL_ID, tr("Podsumowanie nocy po przebudzeniu", "Night summary when you wake up"), NotificationManager.IMPORTANCE_HIGH).apply {
                description = tr("Pokazuje podsumowanie nocy jako baner, gdy pierwszy raz odblokujesz telefon rano.", "Shows the night summary as a banner when you first unlock the phone in the morning.")
                setSound(null, null)
                enableVibration(false)
            },
        )
        val open = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java).putExtra(EXTRA_OPEN_REPORT, true).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val end = night.sleepEndMs ?: System.currentTimeMillis()
        val all = lines(stats, events, previous, nap)
        val inbox = Notification.InboxStyle().setBigContentTitle(title(night, stats, nap, end))
        all.forEach { inbox.addLine(it) }
        val builder = Notification.Builder(context, if (banner) WAKE_CHANNEL_ID else CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_chrapak)
            .setContentTitle(title(night, stats, nap, end))
            .setContentText(all.firstOrNull() ?: text(stats, previous, nap))
            .setStyle(inbox)
            .setContentIntent(open)
            .setCategory(Notification.CATEGORY_STATUS)
            .setShowWhen(true)
            .setWhen(end)
            .setAutoCancel(true)
        builder.addAction(0, tr("Raport", "Report"), open)
        if (stats.count > 0 || stats.suspectCount > 0 || stats.breathingMs > 0) {
            val openRecordings = PendingIntent.getActivity(
                context,
                2,
                Intent(context, MainActivity::class.java).putExtra(EXTRA_OPEN_RECORDINGS, true).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            builder.addAction(0, tr("Posłuchaj", "Listen"), openRecordings)
        }
        manager.notify(NOTIFICATION_ID, builder.build())
    }

    private const val PENDING_FILE = "summary"
    private const val PENDING_NIGHT = "pending_night"
    private const val PENDING_AT = "pending_at"

    private const val DIAGNOSTIC_NOTIFICATION_ID = 6

    fun diagnosticText(clips: Int, dropped: Int): String =
        if (clips > 0) tr(
            "Posłuchaj ${clips} ${plural(clips, "odrzuconego dźwięku", "odrzuconych dźwięków", "odrzuconych dźwięków")} w Raporcie i sprawdź, czy któryś to chrapanie.",
            "Listen to ${counted(clips, "dropped sound", "dropped sounds")} in the Report and check whether any of them is snoring.",
        )
        else if (dropped > 0) tr(
            "Model odrzucił ${dropped} ${plural(dropped, "dźwięk", "dźwięki", "dźwięków")}. Szczegóły są w karcie diagnostyki w Raporcie.",
            "The model dropped ${counted(dropped, "sound", "sounds")}. The details are in the diagnostics card in the Report.",
        )
        else tr("Przez całą noc próg nie złapał żadnego dźwięku. Szczegóły są w karcie diagnostyki w Raporcie.", "The threshold caught no sound all night. The details are in the diagnostics card in the Report.")

    /** After a night in diagnostic mode: a nudge to listen to what was dropped, while it is fresh. */
    fun postDiagnosticReady(context: Context, clips: Int, dropped: Int) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, tr("Podsumowanie nocy", "Night summary"), NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(
            context,
            3,
            Intent(context, MainActivity::class.java).putExtra(EXTRA_OPEN_REPORT, true).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val body = diagnosticText(clips, dropped)
        manager.notify(
            DIAGNOSTIC_NOTIFICATION_ID,
            Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_chrapak)
                .setContentTitle(tr("Noc diagnostyczna nagrana", "Diagnostic night recorded"))
                .setContentText(body)
                .setStyle(Notification.BigTextStyle().bigText(body))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build(),
        )
    }
}
