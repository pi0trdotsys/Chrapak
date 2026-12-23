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
import app.chrapak.data.NightEntity
import app.chrapak.data.NightRepository
import app.chrapak.data.SessionEntry
import app.chrapak.data.SessionLog
import app.chrapak.detection.NightDiagnostics
import app.chrapak.ui.classNamePl
import app.chrapak.ui.durationLabel
import app.chrapak.ui.events.ClipPlayer
import app.chrapak.ui.plural
import app.chrapak.ui.theme.Palette
import app.chrapak.ui.timeLabel
import java.util.Locale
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
                Text("Diagnostyka nagrania", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = { open = !open }) { Text(if (open) "Zwiń" else "Pokaż") }
            }
            Text(verdict(d), style = MaterialTheme.typography.bodyMedium)
            if (breaks.isNotEmpty()) {
                Text("Przerwy w nasłuchu", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                    Text("Odrzucone dźwięki (tryb diagnostyczny)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                    Text("Posłuchaj: jeśli któryś to chrapanie, model go przeoczył.", color = Palette.mutedForeground, style = MaterialTheme.typography.bodySmall)
                    d.clips.sortedBy { it.startMs }.forEach { clip ->
                        val file = repo.diagnosticClip(night.id, clip.file)
                        val id = "diag-${night.id}-${clip.file}"
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { file?.let { player.toggle(id, it) } }, enabled = file != null) {
                                Text(if (player.playingId == id) "Stop" else "▶")
                            }
                            Column(Modifier.weight(1f)) {
                                Text("${timeLabel(clip.startMs)} · ${durationLabel(clip.durationMs)}", style = MaterialTheme.typography.bodyMedium)
                                Text("${clip.reason} · chrapanie ${score(clip.snoring)} · mowa/TV ${score(clip.awake)}", color = Palette.mutedForeground, style = MaterialTheme.typography.bodySmall)
                                if (clip.topClasses.isNotEmpty()) {
                                    Text(
                                        "Model słyszał: " + clip.topClasses.joinToString(", ") { (label, p) -> "${classNamePl(label)} ${(p * 100).roundToInt()}%" },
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
    SessionLog.START -> "nasłuch wznowiony (${e.detail})"
    SessionLog.END -> "nasłuch zakończony: ${e.detail}"
    SessionLog.ALERT -> "powiadomienie: " + when (e.detail) {
        "UPDATED" -> "czuwanie wyłączone po aktualizacji"
        "REBOOTED" -> "czuwanie wyłączone po restarcie"
        "STOPPED_IN_WINDOW" -> "system zatrzymał aplikację w trakcie nocy"
        "WINDOW_START_FAILED" -> "nasłuch nie wystartował na początku okna"
        "REFUSED" -> "Android nie pozwolił włączyć mikrofonu w tle"
        else -> e.detail
    }
    else -> e.detail
}

private fun score(v: Float) = String.format(Locale.forLanguageTag("pl"), "%.2f", v)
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
        d.string("classifierLoaded") == "false" -> "Model YAMNet się nie wczytał: zapisuje się wszystko, co przejdzie próg, bez oceny."
        listened < 10 * 60_000L -> "Nasłuch trwał tylko ${durationLabel(listened)} (${d.string("endReason") ?: "przerwany"})."
        listened > 0 && inUse > listened / 2 -> "Przez większość czasu telefon był w użyciu (ekran, dźwięk lub rozmowa), więc dźwięki były pomijane."
        gateOpen < 0.005f && dropped + counted == 0 -> "Próg prawie się nie otwierał: w pokoju było bardzo cicho albo próg jest za wysoki dla tego miejsca."
        counted == 0 && noSnoring > 0 && best < 0.05f -> "Próg łapał dźwięki, ale model w żadnym nie usłyszał chrapania (najwyżej ${score(best)})."
        counted == 0 && best >= 0.05f -> "Model słyszał coś podobnego do chrapania, ale poniżej progu (najwyżej ${score(best)}). Warto nagrać noc w trybie diagnostycznym."
        else -> "${counted} ${plural(counted, "epizod", "epizody", "epizodów")} policzonych, ${dropped} ${plural(dropped, "dźwięk odrzucony", "dźwięki odrzucone", "dźwięków odrzuconych")}."
    }
}

internal fun lines(d: NightDiagnostics.Parsed): List<Pair<String, String>> {
    val frames = d.long("frames")
    val gateOpen = if (frames == 0L) 0f else d.long("activeFrames") * 100f / frames
    val buckets = d.scoreBuckets
    val bucketText = if (buckets.size == 6) listOf("0", "0,02", "0,05", "0,1", "0,3", "0,5").zip(buckets).joinToString(" · ") { (edge, n) -> "≥$edge: $n" } else "–"
    return buildList {
        add("Nasłuch" to durationLabel(d.long("listenedMs")))
        if (d.long("micDownMs") > 0) add("Mikrofon niedostępny" to durationLabel(d.long("micDownMs")))
        add("Telefon w użyciu" to durationLabel(d.long("phoneInUseMs")) +
            d.inUseBy.entries.joinToString(prefix = if (d.inUseBy.isEmpty()) "" else " (", postfix = if (d.inUseBy.isEmpty()) "" else ")") { (why, ms) -> "$why ${durationLabel(ms)}" })
        add("Koniec" to (d.string("endReason") ?: "przerwany (system zamknął aplikację?)"))
        add("Mikrofon" to (d.string("micSource") ?: "–"))
        add("Model" to if (d.string("classifierLoaded") == "true") "działa" else "nie wczytał się")
        add("Próg bramki" to db(d.float("thresholdDb")))
        add("Szum pokoju (mediana)" to db(d.float("floorMedianDb")))
        add("Głośne chwile (90. percentyl)" to db(d.float("peakP90Db")))
        add("Próg otwarty" to String.format(Locale.forLanguageTag("pl"), "%.1f%% czasu", gateOpen))
        add("Policzone jako chrapanie" to "${d.int("counted")}")
        add("Niepewne" to "${d.int("uncertain")}")
        d.dropped.forEach { (reason, n) -> add("Odrzucone: $reason" to "$n") }
        add("Za krótkie" to "${d.int("tooShort")}")
        if (d.droppedHeard.isNotEmpty()) {
            val heard = d.droppedHeard.entries.sortedByDescending { it.value }.take(6)
            add("Co słyszał model w odrzuconych" to heard.joinToString(", ") { (label, n) -> "${classNamePl(label)} $n" })
        }
        val best = d.float("bestDroppedSnoring") ?: 0f
        if (best > 0f) add("Najwyższa ocena wśród odrzuconych" to "${score(best)} o ${timeLabel(d.long("bestDroppedAtMs"))}")
        add("Oceny chrapania" to bucketText)
    }
}
