package app.chrapak.ui.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.chrapak.AppLanguage
import app.chrapak.counted
import app.chrapak.data.NightEntity
import app.chrapak.data.NightRepository
import app.chrapak.data.SessionEntry
import app.chrapak.data.SessionLog
import app.chrapak.data.recordedText
import app.chrapak.detection.NightDiagnostics
import app.chrapak.tr
import app.chrapak.ui.className
import app.chrapak.ui.durationLabel
import app.chrapak.ui.events.ClipPlayer
import app.chrapak.ui.plural
import app.chrapak.ui.theme.Palette
import app.chrapak.ui.timeLabel
import kotlin.math.roundToInt

/**
 * What the detector saw during the night: how long it listened, how often the threshold opened,
 * what the model said and why sounds were dropped. It answers "was the room quiet, or did the
 * detector throw the snoring away?", which an empty report alone cannot.
 */
@Composable
fun DiagnosticsCard(repo: NightRepository, night: NightEntity, player: ClipPlayer) {
    val diag by produceState<NightDiagnostics.Parsed?>(null, night.id) { value = repo.diagnostics(night.id) }
    val breaks by produceState(emptyList<SessionEntry>(), night.id, night.sleepEndMs) { value = repo.interruptions(night) }
    val d = diag ?: return
    // A night with clips to listen to opens straight away: that is what the morning check is for.
    var open by remember(night.id, d.clips.size) { mutableStateOf(d.clips.isNotEmpty()) }

    Card(colors = CardDefaults.cardColors(containerColor = Palette.card)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Diagnostyka nagrania", "Recording diagnostics"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = { open = !open }) { Text(if (open) tr("Zwiń", "Hide") else tr("Pokaż", "Show")) }
            }
            Text(verdict(d), style = MaterialTheme.typography.bodyMedium)
            if (breaks.isNotEmpty()) {
                Text(tr("Przerwy w nasłuchu", "Breaks in listening"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                breaks.forEach { e ->
                    Text("${timeLabel(e.atMs)} · ${breakLabel(e)}", color = Palette.amber, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (open) {
                lines(d).forEach { (label, value) ->
                    Row(Modifier.fillMaxWidth()) {
                        Text(label, color = Palette.mutedForeground, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text(value, style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (d.clips.isNotEmpty()) {
                    Text(tr("Odrzucone dźwięki (tryb diagnostyczny)", "Dropped sounds (diagnostic mode)"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                    Text(tr("Posłuchaj: jeśli któryś to chrapanie, model go przeoczył.", "Have a listen: if one of them is snoring, the model missed it."), color = Palette.mutedForeground, style = MaterialTheme.typography.bodySmall)
                    d.clips.sortedBy { it.startMs }.forEach { clip ->
                        val file = repo.diagnosticClip(night.id, clip.file)
                        val id = "diag-${night.id}-${clip.file}"
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { file?.let { player.toggle(id, it) } }, enabled = file != null) {
                                Text(if (player.playingId == id) "Stop" else "▶")
                            }
                            Column(Modifier.weight(1f)) {
                                Text("${timeLabel(clip.startMs)} · ${durationLabel(clip.durationMs)}", style = MaterialTheme.typography.bodyMedium)
                                Text(tr("${clip.reason} · chrapanie ${score(clip.snoring)} · mowa/TV ${score(clip.awake)}", "${recordedText(clip.reason)} · snoring ${score(clip.snoring)} · speech/TV ${score(clip.awake)}"), color = Palette.mutedForeground, style = MaterialTheme.typography.bodySmall)
                                if (clip.topClasses.isNotEmpty()) {
                                    Text(
                                        tr("Model słyszał: ", "The model heard: ") + clip.topClasses.joinToString(", ") { (label, p) -> "${className(label)} ${(p * 100).roundToInt()}%" },
                                        color = Palette.mutedForeground,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                        if (player.playingId == id) {
                            LinearProgressIndicator(progress = { player.progress }, modifier = Modifier.fillMaxWidth(), color = Palette.primary, trackColor = Palette.border)
                        }
                    }
                }
            }
        }
    }
}

private fun breakLabel(e: SessionEntry) = when (e.kind) {
    SessionLog.START -> tr("nasłuch wznowiony (${e.detail})", "listening resumed (${recordedText(e.detail)})")
    SessionLog.END -> tr("nasłuch zakończony: ${e.detail}", "listening ended: ${recordedText(e.detail)}")
    SessionLog.ALERT -> tr("powiadomienie: ", "notification: ") + when (e.detail) {
        "UPDATED" -> tr("czuwanie wyłączone po aktualizacji", "standby off after an update")
        "REBOOTED" -> tr("czuwanie wyłączone po restarcie", "standby off after a restart")
        "STOPPED_IN_WINDOW" -> tr("system zatrzymał aplikację w trakcie nocy", "the system stopped the app during the night")
        "WINDOW_START_FAILED" -> tr("nasłuch nie wystartował na początku okna", "listening did not start on schedule")
        "REFUSED" -> tr("Android nie pozwolił włączyć mikrofonu w tle", "Android did not allow the microphone in the background")
        else -> recordedText(e.detail)
    }
    else -> recordedText(e.detail)
}

private fun score(v: Float) = String.format(AppLanguage.locale, "%.2f", v)
private fun db(v: Float?) = v?.let { "${it.roundToInt()} dBFS" } ?: "–"

/** One sentence that says what most likely happened. */
internal fun verdict(d: NightDiagnostics.Parsed): String {
    val listened = d.long("listenedMs")
    val inUse = d.long("phoneInUseMs")
    val gateOpen = if (d.long("frames") == 0L) 0f else d.long("activeFrames").toFloat() / d.long("frames")
    val counted = d.int("counted")
    val dropped = d.dropped.values.sum()
    val noSnoring = d.dropped["model nie słyszy chrapania"] ?: 0
    val best = d.float("bestDroppedSnoring") ?: 0f
    return when {
        d.string("classifierLoaded") == "false" -> tr("Model YAMNet się nie wczytał: zapisuje się wszystko, co przejdzie próg, bez oceny.", "The YAMNet model did not load: everything above the threshold is saved, without a verdict.")
        listened < 10 * 60_000L -> recordedText(d.string("endReason") ?: "przerwany").let { why ->
            tr("Nasłuch trwał tylko ${durationLabel(listened)} ($why).", "Listening lasted only ${durationLabel(listened)} ($why).")
        }
        listened > 0 && inUse > listened / 2 -> tr("Przez większość czasu telefon był w użyciu (ekran, dźwięk lub rozmowa), więc dźwięki były pomijane.", "The phone was in use most of the time (screen, sound or a call), so sounds were skipped.")
        gateOpen < 0.005f && dropped + counted == 0 -> tr("Próg prawie się nie otwierał: w pokoju było bardzo cicho albo próg jest za wysoki dla tego miejsca.", "The threshold was hardly ever crossed: the room was very quiet, or the threshold is too high for this place.")
        counted == 0 && noSnoring > 0 && best < 0.05f -> tr("Próg łapał dźwięki, ale model w żadnym nie usłyszał chrapania (najwyżej ${score(best)}).", "The threshold caught sounds, but the model heard no snoring in any of them (${score(best)} at most).")
        counted == 0 && best >= 0.05f -> tr("Model słyszał coś podobnego do chrapania, ale poniżej progu (najwyżej ${score(best)}). Warto nagrać noc w trybie diagnostycznym.", "The model heard something like snoring, but below its limit (${score(best)} at most). Try recording a night in diagnostic mode.")
        else -> tr(
            "${counted} ${plural(counted, "epizod", "epizody", "epizodów")} policzonych, ${dropped} ${plural(dropped, "dźwięk odrzucony", "dźwięki odrzucone", "dźwięków odrzuconych")}.",
            "${app.chrapak.counted(counted, "episode", "episodes")} counted, ${counted(dropped, "sound", "sounds")} dropped.",
        )
    }
}

internal fun lines(d: NightDiagnostics.Parsed): List<Pair<String, String>> {
    val frames = d.long("frames")
    val gateOpen = if (frames == 0L) 0f else d.long("activeFrames") * 100f / frames
    val buckets = d.scoreBuckets
    val bucketText = if (buckets.size == 6) tr("0|0,02|0,05|0,1|0,3|0,5", "0|0.02|0.05|0.1|0.3|0.5").split('|').zip(buckets).joinToString(" · ") { (edge, n) -> "≥$edge: $n" } else "–"
    return buildList {
        add(tr("Nasłuch", "Listening") to durationLabel(d.long("listenedMs")))
        if (d.long("micDownMs") > 0) add(tr("Mikrofon niedostępny", "Microphone unavailable") to durationLabel(d.long("micDownMs")))
        add(tr("Telefon w użyciu", "Phone in use") to durationLabel(d.long("phoneInUseMs")) +
            d.inUseBy.entries.joinToString(prefix = if (d.inUseBy.isEmpty()) "" else " (", postfix = if (d.inUseBy.isEmpty()) "" else ")") { (why, ms) -> "${recordedText(why)} ${durationLabel(ms)}" })
        add(tr("Koniec", "End") to (d.string("endReason")?.let(::recordedText) ?: tr("przerwany (system zamknął aplikację?)", "interrupted (did the system close the app?)")))
        add(tr("Mikrofon", "Microphone") to (d.string("micSource") ?: "–"))
        add("Model" to if (d.string("classifierLoaded") == "true") tr("działa", "works") else tr("nie wczytał się", "did not load"))
        add(tr("Próg bramki", "Gate threshold") to db(d.float("thresholdDb")))
        add(tr("Szum pokoju (mediana)", "Room noise (median)") to db(d.float("floorMedianDb")))
        add(tr("Głośne chwile (90. percentyl)", "Loud moments (90th percentile)") to db(d.float("peakP90Db")))
        add(tr("Próg otwarty", "Threshold crossed") to String.format(AppLanguage.locale, tr("%.1f%% czasu", "%.1f%% of the time"), gateOpen))
        add(tr("Policzone jako chrapanie", "Counted as snoring") to "${d.int("counted")}")
        add(tr("Niepewne", "Uncertain") to "${d.int("uncertain")}")
        d.dropped.forEach { (reason, n) -> add(tr("Odrzucone: $reason", "Dropped: ${recordedText(reason)}") to "$n") }
        add(tr("Za krótkie", "Too short") to "${d.int("tooShort")}")
        if (d.droppedHeard.isNotEmpty()) {
            val heard = d.droppedHeard.entries.sortedByDescending { it.value }.take(6)
            add(tr("Co słyszał model w odrzuconych", "What the model heard in the dropped ones") to heard.joinToString(", ") { (label, n) -> "${className(label)} $n" })
        }
        val best = d.float("bestDroppedSnoring") ?: 0f
        if (best > 0f) add(tr("Najwyższa ocena wśród odrzuconych", "Highest score among the dropped") to tr("${score(best)} o ${timeLabel(d.long("bestDroppedAtMs"))}", "${score(best)} at ${timeLabel(d.long("bestDroppedAtMs"))}"))
        add(tr("Oceny chrapania", "Snoring scores") to bucketText)
    }
}
