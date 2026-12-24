package app.chrapak.ui.report

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.chrapak.counted
import app.chrapak.data.NightEntity
import app.chrapak.data.isSnoring
import app.chrapak.data.NightRepository
import app.chrapak.data.SnoreEventEntity
import app.chrapak.health.NightHealth
import app.chrapak.report.NightReport
import app.chrapak.report.NightStats
import app.chrapak.tr
import app.chrapak.ui.dateLabel
import app.chrapak.data.isNap
import app.chrapak.ui.plural
import app.chrapak.ui.dbLabel
import app.chrapak.ui.decimal
import app.chrapak.ui.durationLabel
import app.chrapak.ui.events.ClipPlayer
import app.chrapak.ui.events.EventSheet
import app.chrapak.ui.stageLabel
import app.chrapak.service.ListeningState
import app.chrapak.ui.theme.LocalPalette
import app.chrapak.ui.theme.Palette
import app.chrapak.ui.timeLabel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class NightData(val events: List<SnoreEventEntity>, val health: NightHealth, val connected: Boolean)

@Composable
fun ReportScreen(
    repo: NightRepository,
    nightId: String?,
    version: Int,
    player: ClipPlayer,
    onNightChange: (String) -> Unit,
    onOpenEvents: (events: List<SnoreEventEntity>, health: NightHealth) -> Unit,
    onChanged: () -> Unit,
    onAnalyze: (SnoreEventEntity) -> Unit,
) {
    val nights by produceState<List<NightEntity>?>(null, version) { value = repo.nights() }
    val all = nights
    if (all == null) {
        Text(tr("Wczytywanie…", "Loading…"), Modifier.padding(24.dp), color = Palette.mutedForeground)
        return
    }
    if (all.isEmpty()) {
        EmptyReport()
        return
    }
    val index = (all.indexOfFirst { it.id == nightId }.takeIf { it >= 0 }) ?: 0
    val night = all[index]
    val data by produceState<NightData?>(null, night.id, version) {
        value = null
        val events = repo.events(night.id)
        value = NightData(events, repo.health(night, events), repo.healthConnected())
    }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Spacer(Modifier.height(8.dp))
        Column {
            Text(tr("TWÓJ PORANNY RAPORT", "YOUR MORNING REPORT"), style = MaterialTheme.typography.labelSmall, color = Palette.mutedForeground)
            Text(tr("Dzień dobry, spokojnie.", "Good morning, take it easy."), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        val listening by ListeningState.status.collectAsState()
        // Only the night the service is recording right now is "in progress"; an unclosed older one was cut short.
        val inProgress = listening.listening && night.sleepEndMs == null && night.sleepStartMs >= (listening.sinceMs ?: Long.MAX_VALUE) - 10_000
        NightSelector(
            night = night,
            inProgress = inProgress,
            canPrev = index < all.lastIndex,
            canNext = index > 0,
            onPrev = { onNightChange(all[index + 1].id) },
            onNext = { onNightChange(all[index - 1].id) },
        )
        val current = data
        if (current == null) {
            Text(tr("Wczytywanie nocy…", "Loading the night…"), color = Palette.mutedForeground)
        } else {
            NightContent(repo, night, current, player, onOpenEvents, onChanged, onAnalyze, canDelete = !inProgress)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun EmptyReport() {
    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr("Ta noc jest jeszcze przed Tobą", "This night is still ahead of you"), style = MaterialTheme.typography.headlineSmall)
        Text(tr("Nie ma jeszcze nagrań. Włącz nasłuch na ekranie Noc przed snem.", "No recordings yet. Start listening on the Night screen before you fall asleep."), color = Palette.mutedForeground)
    }
}

@Composable
private fun NightSelector(night: NightEntity, inProgress: Boolean, canPrev: Boolean, canNext: Boolean, onPrev: () -> Unit, onNext: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Palette.card)) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onPrev, enabled = canPrev) { Text("‹") }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(dateLabel(night.sleepStartMs), style = MaterialTheme.typography.titleMedium)
                val end = night.sleepEndMs
                Text(
                    if (end == null) tr("od ${timeLabel(night.sleepStartMs)}", "from ${timeLabel(night.sleepStartMs)}") + " · " + if (inProgress) tr("w trakcie", "in progress") else tr("przerwana", "cut short") else "${timeLabel(night.sleepStartMs)} – ${timeLabel(end)} · ${durationLabel(end - night.sleepStartMs)}",
                    color = Palette.mutedForeground,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            TextButton(onClick = onNext, enabled = canNext) { Text("›") }
        }
    }
}

@Composable
private fun NightContent(
    repo: NightRepository,
    night: NightEntity,
    data: NightData,
    player: ClipPlayer,
    onOpenEvents: (List<SnoreEventEntity>, NightHealth) -> Unit,
    onChanged: () -> Unit,
    onAnalyze: (SnoreEventEntity) -> Unit,
    canDelete: Boolean,
) {
    val scope = rememberCoroutineScope()
    val stats = NightReport.stats(night, data.events)
    var confirmDelete by remember(night.id) { mutableStateOf(false) }
    var selected by remember(night.id, data.events) { mutableStateOf<SnoreEventEntity?>(null) }
    val endMs = repo.endOf(night, data.events)

    if (data.events.isEmpty()) {
        Text(tr("W tej nocy nie wykryto chrapania.", "No snoring was detected this night."), color = Palette.mutedForeground)
    }
    ScoreSection(stats, stillRecording = night.sleepEndMs == null)
    StatsGrid(stats)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(tr("Twoja noc, w szczegółach", "Your night in detail"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Palette.card)) {
            Column(Modifier.padding(12.dp)) {
                Timeline(night.sleepStartMs, endMs, data.events, data.health, onEventTap = { selected = it }, connected = data.connected)
                Legend()
            }
        }
        SourceNote(data.health)
        OutlinedButton(onClick = { onOpenEvents(data.events, data.health) }, modifier = Modifier.fillMaxWidth(), enabled = data.events.isNotEmpty()) {
            Text(tr("Zobacz wszystkie nagrania (${data.events.count { it.isSnoring }})", "See all recordings (${data.events.count { it.isSnoring }})"))
        }
    }

    Insights(stats, data)

    DiagnosticsCard(repo, night, player)

    if (canDelete) {
        TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
            Text(if (night.isNap()) tr("Usuń tę drzemkę", "Delete this nap") else tr("Usuń tę noc", "Delete this night"), color = Palette.destructive)
        }
    }
    if (confirmDelete) {
        val what = if (night.isNap()) tr("drzemkę", "nap") else tr("noc", "night")
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(tr("Usunąć $what?", "Delete the $what?")) },
            text = {
                Text(
                    "${dateLabel(night.sleepStartMs)}, ${timeLabel(night.sleepStartMs)}: " +
                        tr(
                            "${data.events.size} ${plural(data.events.size, "nagranie", "nagrania", "nagrań")} i diagnostyka zostaną usunięte z telefonu. Tej operacji nie można cofnąć.",
                            "${counted(data.events.size, "recording", "recordings")} and the diagnostics will be deleted from the phone. This cannot be undone.",
                        ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    player.stop()
                    scope.launch { repo.deleteNight(night); onChanged() }
                }) { Text(tr("Usuń", "Delete"), color = Palette.destructive) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(tr("Anuluj", "Cancel")) } },
        )
    }

    selected?.let { event ->
        EventSheet(
            event = event,
            health = data.health,
            file = repo.clipFile(event),
            player = player,
            onStar = { scope.launch { repo.setStarred(event, !event.starred); selected = null; onChanged() } },
            onFalsePositive = { scope.launch { repo.setFalsePositive(event, !event.falsePositive); selected = null; onChanged() } },
            onDelete = { scope.launch { player.stop(); repo.delete(event); selected = null; onChanged() } },
            onAnalyze = {
                selected = null
                onAnalyze(event)
            },
            onDismiss = { selected = null },
        )
    }
}

@Composable
private fun ScoreSection(stats: NightStats, stillRecording: Boolean) {
    val colors = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Box(Modifier.size(120.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(120.dp)) {
                val stroke = 10.dp.toPx()
                val inset = stroke / 2
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(colors.border, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                drawArc(colors.primary, -90f, 360f * stats.score / 100f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (stats.tooShort) "–" else "${stats.score}", style = MaterialTheme.typography.headlineLarge)
                Text(tr("na 100", "out of 100"), style = MaterialTheme.typography.labelSmall, color = Palette.mutedForeground)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (stats.tooShort) {
                Text(if (stillRecording) tr("Nagrywam", "Recording") else tr("Krótkie nagranie", "Short recording"), color = Palette.primary, style = MaterialTheme.typography.labelLarge)
                Text(
                    if (stillRecording) tr("Wynik pojawi się po 30 minutach nagrania.", "The score appears after 30 minutes of recording.") else tr("Wynik liczę dla nagrań od 30 minut. Chrapanie zajęło ${stats.percent}% czasu.", "Scores start at 30 minutes of recording. Snoring took ${stats.percent}% of the time."),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            } else {
                Text(tr("${NightReport.scoreLabel(stats.score)} chrapanie", "${NightReport.scoreLabel(stats.score)} snoring"), color = Palette.primary, style = MaterialTheme.typography.labelLarge)
                Text(tr("Chrapanie zajęło ${stats.percent}% nocy.", "Snoring took ${stats.percent}% of the night."), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StatsGrid(stats: NightStats) {
    val loudest = tr("Najgłośniej", "Loudest")
    val cells = listOf(
        tr("Czas chrapania", "Snoring time") to durationLabel(stats.snoringMs),
        tr("Część nocy", "Share of the night") to "${stats.percent}%",
        tr("Liczba epizodów", "Episodes") to "${stats.count}",
        tr("Głośny oddech", "Loud breathing") to if (stats.breathingMs > 0) durationLabel(stats.breathingMs) else "–",
        tr("Niepewne", "Uncertain") to "${stats.suspectCount}",
        loudest to (stats.peakDb?.let { dbLabel(it) } ?: "–"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        cells.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (label, value) ->
                    Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = Palette.card)) {
                        Column(Modifier.padding(14.dp)) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = Palette.mutedForeground)
                            Text(value, style = MaterialTheme.typography.titleLarge, color = if (label == loudest) Palette.amber else Palette.foreground)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Legend() {
    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        listOf(tr("Sen", "Sleep") to Palette.primary, tr("Chrapanie", "Snoring") to Palette.amber, tr("Oddech", "Breathing") to Palette.mutedForeground, "SpO₂" to Palette.teal, tr("Tętno", "Heart rate") to Palette.heart).forEach { (name, color) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(8.dp)) { drawCircle(color) }
                Spacer(Modifier.width(5.dp))
                Text(name, style = MaterialTheme.typography.labelSmall, color = Palette.mutedForeground)
            }
        }
    }
}

@Composable
private fun SourceNote(health: NightHealth) {
    val origins = (health.spo2 + health.heartRate).map { it.origin }.distinct()
    val text = when {
        health.isEmpty -> tr("Brak danych z Health Connect dla tej nocy.", "No Health Connect data for this night.")
        else -> tr("Dane z Health Connect: ", "Data from Health Connect: ") + origins.joinToString(", ").ifEmpty { tr("sen", "sleep") }
    }
    Text(text, style = MaterialTheme.typography.labelSmall, color = Palette.mutedForeground)
}

@Composable
private fun Insights(stats: NightStats, data: NightData) {
    val cards = buildList {
        NightReport.remRatio(data.events, data.health.stages)?.takeIf { it >= 1.3 }?.let {
            add(tr("Chrapanie lubi fazę REM", "Snoring likes REM sleep") to tr("W fazie REM chrapiesz ${decimal(it)}× częściej niż w pozostałych fazach snu.", "In REM sleep you snore ${decimal(it)}× more often than in the other stages."))
        }
        NightReport.lowestSpo2NearEvents(data.events, data.health.spo2)?.let { dip ->
            val value = dip.value.roundToInt()
            if (dip.value < 92.0) {
                add(tr("Warto obserwować SpO₂", "Keep an eye on SpO₂") to tr("W czasie chrapania lub do 90 s po nim saturacja spadła do $value% o ${timeLabel(dip.tsMs)}.", "While snoring or up to 90 s after it, your blood oxygen dropped to $value% at ${timeLabel(dip.tsMs)}."))
            } else {
                add(tr("SpO₂ w normie", "SpO₂ is normal") to tr("Najniższa saturacja w czasie chrapania wyniosła $value%.", "The lowest blood oxygen while snoring was $value%."))
            }
        }
        stats.longest?.let { e ->
            val stage = NightReport.stageAt(data.health.stages, e.startMs)?.let { " · ${stageLabel(it)}" }.orEmpty()
            add(tr("Najdłuższy epizod", "Longest episode") to tr("${durationLabel(e.durationMs)} nieprzerwanego chrapania o ${timeLabel(e.startMs)}$stage.", "${durationLabel(e.durationMs)} of unbroken snoring at ${timeLabel(e.startMs)}$stage."))
        }
    }
    if (cards.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr("Wnioski z tej nocy", "What this night shows"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        cards.forEach { (title, text) ->
            Card(colors = CardDefaults.cardColors(containerColor = Palette.card)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(text, color = Palette.mutedForeground, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Text(tr("Obserwacje, nie diagnoza. Jeśli coś Cię niepokoi, porozmawiaj z lekarzem.", "Observations, not a diagnosis. If something worries you, talk to a doctor."), style = MaterialTheme.typography.labelSmall, color = Palette.mutedForeground)
    }
}
