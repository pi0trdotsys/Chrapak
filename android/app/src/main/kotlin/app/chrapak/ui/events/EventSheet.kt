package app.chrapak.ui.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.chrapak.data.EpisodeKind
import app.chrapak.data.SnoreBoundary
import app.chrapak.data.SnoreEventEntity
import app.chrapak.data.kind
import app.chrapak.health.NightHealth
import app.chrapak.report.NightReport
import app.chrapak.tr
import app.chrapak.ui.dbLabel
import app.chrapak.ui.durationLabel
import app.chrapak.ui.stageLabel
import app.chrapak.ui.theme.Palette
import app.chrapak.ui.timeLabel
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt

/** Context for one episode: when, how loud, what sleep stage and SpO2 around it. */
fun eventFacts(event: SnoreEventEntity, health: NightHealth): List<String> {
    val facts = mutableListOf(tr("${durationLabel(event.durationMs)} · szczyt ${dbLabel(event.peakDb)}", "${durationLabel(event.durationMs)} · peak ${dbLabel(event.peakDb)}"))
    NightReport.stageAt(health.stages, event.startMs)?.let { facts += stageLabel(it) }
    val dip = NightReport.lowestSpo2NearEvents(listOf(event), health.spo2)
    if (dip != null) facts += "SpO₂ min ${dip.value.roundToInt()}%"
    facts += tr("pewność ${(event.confidence * 100).roundToInt()}%", "confidence ${(event.confidence * 100).roundToInt()}%")
    event.tonality?.let { facts += tr("tonalność ${(it * 100).roundToInt()}%", "tonality ${(it * 100).roundToInt()}%") }
    return facts
}

/**
 * Why the episode landed where it did, in one line: how often snoring beat breathing against the
 * boundary, or the sleeper's own label. Empty for recordings made before the split.
 */
fun boundaryLine(event: SnoreEventEntity): String? {
    val boundary = (SnoreBoundary.share * 100).roundToInt()
    val verdict = when (event.kind) {
        EpisodeKind.SNORING -> tr("chrapanie", "snoring")
        EpisodeKind.BREATHING -> tr("głośny oddech", "loud breathing")
        EpisodeKind.UNCERTAIN -> tr("niepewne", "uncertain")
        EpisodeKind.FALSE_ALARM -> tr("fałszywy alarm", "false alarm")
    }
    val wins = event.snoreWins
    val voiced = event.voicedWindows
    val bWins = event.boutWins
    val bVoiced = event.boutVoiced
    return when {
        event.userLabel != null -> tr("Twoja ocena → $verdict", "Your rating → $verdict")
        bWins != null && bVoiced != null && bVoiced > 0 && bVoiced != voiced ->
            tr("Cały ciąg: chrapanie wygrało z oddechem w $bWins z $bVoiced s (${bWins * 100 / bVoiced}%, granica $boundary%) → $verdict", "The whole run: snoring beat breathing in $bWins of $bVoiced s (${bWins * 100 / bVoiced}%, boundary $boundary%) → $verdict") +
                (if (wins != null && voiced != null && voiced > 0) tr(". W tym kawałku: $wins z $voiced s.", ". In this piece: $wins of $voiced s.") else "")
        wins != null && voiced != null && voiced > 0 ->
            tr("Chrapanie wygrało z oddechem w $wins z $voiced s (${wins * 100 / voiced}%, granica $boundary%) → $verdict", "Snoring beat breathing in $wins of $voiced s (${wins * 100 / voiced}%, boundary $boundary%) → $verdict")
        else -> null
    }
}

@Composable
fun PlayButton(event: SnoreEventEntity, file: File?, player: ClipPlayer) {
    val playing = player.playingId == event.id
    OutlinedButton(onClick = { if (file != null) player.toggle(event.id, file) }, enabled = file != null) {
        Text(if (playing) tr("Wstrzymaj", "Pause") else tr("Odtwórz", "Play"))
    }
    LaunchedEffect(playing) {
        while (playing) {
            player.tick()
            delay(200)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventSheet(
    event: SnoreEventEntity,
    health: NightHealth,
    file: File?,
    player: ClipPlayer,
    onStar: () -> Unit,
    onFalsePositive: () -> Unit,
    onDelete: () -> Unit,
    onAnalyze: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = {
            player.stop()
            onDismiss()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Palette.card,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(tr("NAGRANIE CHRAPANIA", "SNORING CLIP"), style = MaterialTheme.typography.labelSmall, color = Palette.mutedForeground)
            Text(tr("Epizod o ${timeLabel(event.startMs)}", "Episode at ${timeLabel(event.startMs)}"), style = MaterialTheme.typography.headlineSmall)
            eventFacts(event, health).forEach { Text(it, color = Palette.mutedForeground) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PlayButton(event, file, player)
                OutlinedButton(onClick = {
                    player.stop()
                    onAnalyze()
                }, enabled = file != null) { Text(tr("Analiza", "Analysis")) }
            }
            if (player.playingId == event.id) {
                LinearProgressIndicator(progress = { player.progress }, modifier = Modifier.fillMaxWidth(), color = Palette.primary, trackColor = Palette.border)
            }
            if (file == null) Text(tr("Brak pliku audio dla tego epizodu.", "There is no audio file for this episode."), color = Palette.mutedForeground)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onStar) { Text(if (event.starred) tr("Odepnij", "Unpin") else tr("Zachowaj", "Keep")) }
                TextButton(onClick = onFalsePositive) { Text(if (event.falsePositive) tr("To chrapanie", "It is snoring") else tr("Fałszywy alarm", "False alarm")) }
                TextButton(onClick = onDelete) { Text(tr("Usuń", "Delete"), color = Palette.destructive) }
            }
        }
    }
}
