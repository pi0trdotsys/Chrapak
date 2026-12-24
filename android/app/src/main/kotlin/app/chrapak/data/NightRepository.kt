package app.chrapak.data

import android.content.Context
import app.chrapak.health.HealthConnectSource
import app.chrapak.health.NightHealth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** What the report and clip list need for one night: our events plus whatever Health Connect has. */
class NightRepository(
    private val context: Context,
    private val db: ChrapakDatabase,
    private val health: HealthConnectSource,
) {
    suspend fun nights(): List<NightEntity> = db.nights().all()

    suspend fun events(nightId: String): List<SnoreEventEntity> = db.events().forNight(nightId)

    /** End of a night; one still being recorded ends at its last event or now. */
    fun endOf(night: NightEntity, events: List<SnoreEventEntity>): Long =
        night.sleepEndMs ?: maxOf(night.sleepStartMs, events.maxOfOrNull { it.startMs + it.durationMs } ?: 0L)

    /** Health data for the night window, padded a little because a ring may log slightly earlier or later. */
    suspend fun health(night: NightEntity, events: List<SnoreEventEntity>): NightHealth =
        health.readNight(night.sleepStartMs - PAD_MS, endOf(night, events) + PAD_MS)

    suspend fun healthConnected(): Boolean = health.hasPermissions()

    /** Sleep, SpO2 and heart rate for an arbitrary window; the settings preview uses the last 24 hours. */
    suspend fun healthBetween(fromMs: Long, toMs: Long): NightHealth = health.readNight(fromMs, toMs)

    /**
     * Removes a whole night: its episodes, their clips, the diagnostics and the night itself.
     * Nothing is kept, so the caller asks first.
     */
    suspend fun deleteNight(night: NightEntity) = withContext(Dispatchers.IO) {
        db.events().forNight(night.id).forEach { e -> e.clipPath?.let { File(context.filesDir, it).delete() } }
        File(context.filesDir, "clips/${night.id}").deleteRecursively()
        File(context.filesDir, "diagnostics/${night.id}").deleteRecursively()
        File(context.filesDir, "diagnostics/${night.id}.txt").delete()
        db.events().deleteForNight(night.id)
        db.nights().delete(night.id)
    }

    /** What the detector saw during this night, or null for recordings made before diagnostics existed. */
    suspend fun diagnostics(nightId: String): app.chrapak.detection.NightDiagnostics.Parsed? = withContext(Dispatchers.IO) {
        File(context.filesDir, "diagnostics/$nightId.txt").takeIf { it.isFile }
            ?.let { app.chrapak.detection.NightDiagnostics.parse(it.readText()) }
    }

    /** Microphone failures, restarts and unexpected ends during this night, from the session log. */
    suspend fun interruptions(night: NightEntity): List<SessionEntry> = withContext(Dispatchers.IO) {
        val end = (night.sleepEndMs ?: System.currentTimeMillis()) + 2 * 60_000L
        SessionLog.interruptions(SessionLog.read(context.filesDir), night.sleepStartMs, end)
    }

    /** A dropped sound kept for review in diagnostic mode. */
    fun diagnosticClip(nightId: String, name: String): File? =
        File(context.filesDir, "diagnostics/$nightId/$name").takeIf { it.isFile }

    fun clipFile(event: SnoreEventEntity): File? =
        event.clipPath?.let { File(context.filesDir, it) }?.takeIf { it.exists() }

    suspend fun setStarred(event: SnoreEventEntity, starred: Boolean) = db.events().setStarred(event.id, starred)

    /**
     * The sleeper's verdict on one episode ([LABEL_SNORING], [LABEL_BREATHING] or null to clear it).
     * The boundary is fitted again at once, so every night is read with the new line.
     */
    suspend fun setUserLabel(event: SnoreEventEntity, label: String?): SnoreBoundary.Fit {
        db.events().setUserLabel(event.id, label)
        return refitBoundary()
    }

    /**
     * Once per install: fills in the stretch totals for nights recorded before stretches were judged
     * as a whole, so their report follows the same rule. Nights older than the window counts are skipped.
     */
    suspend fun harmonizeOldNightsOnce() = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences("bouts", Context.MODE_PRIVATE)
        if (prefs.getBoolean("done_v1", false)) return@withContext
        db.nights().all().forEach { harmonizeBouts(db.events(), it.id) }
        prefs.edit().putBoolean("done_v1", true).apply()
    }

    /** Fits the snoring/breathing boundary to every label so far and saves it. */
    suspend fun refitBoundary(): SnoreBoundary.Fit = withContext(Dispatchers.IO) {
        val labelled = db.events().labelled().mapNotNull { e -> e.decidingShare?.let { it to (e.userLabel == LABEL_SNORING) } }
        SnoreBoundary.fit(labelled).also { SnoreBoundary.save(context, it.share) }
    }

    /** A false alarm no longer counts towards its stretch, so the rest of the stretch is judged again. */
    suspend fun setFalsePositive(event: SnoreEventEntity, value: Boolean) {
        db.events().setFalsePositive(event.id, value)
        harmonizeBouts(db.events(), event.nightId)
    }

    suspend fun delete(event: SnoreEventEntity) {
        event.clipPath?.let { File(context.filesDir, it).delete() }
        db.events().delete(event.id)
        harmonizeBouts(db.events(), event.nightId)
    }

    /** Every night with its episodes and the space its clips take, newest first, for the Recordings tab. */
    suspend fun recordings(): List<NightRecordings> = withContext(Dispatchers.IO) {
        db.nights().all().map { night ->
            val events = db.events().forNight(night.id)
            NightRecordings(night, events, events.sumOf { clipFile(it)?.length() ?: 0L })
        }
    }

    private companion object {
        const val PAD_MS = 30 * 60_000L
    }
}

/** One night as the Recordings tab lists it. */
data class NightRecordings(val night: NightEntity, val events: List<SnoreEventEntity>, val clipBytes: Long) {
    val snoring: Int get() = events.count { it.isSnoring }
    val uncertain: Int get() = events.count { it.isUncertain }
    val breathing: Int get() = events.count { it.isBreathing }
}
