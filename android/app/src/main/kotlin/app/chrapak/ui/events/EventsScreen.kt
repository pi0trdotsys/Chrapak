package app.chrapak.ui.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.chrapak.data.NightRepository
import app.chrapak.data.SnoreEventEntity
import app.chrapak.data.LABEL_BREATHING
import app.chrapak.data.LABEL_SNORING
import app.chrapak.data.isBreathing
import app.chrapak.data.isSnoring
import app.chrapak.data.isUncertain
import app.chrapak.health.NightHealth
import app.chrapak.tr
import app.chrapak.ui.theme.Palette
import app.chrapak.ui.timeLabel
import kotlinx.coroutines.launch

private enum class Filter(private val pl: String, private val en: String) {
    SNORING("Chrapanie", "Snoring"),
    BREATHING("Głośny oddech", "Loud breathing"),
    UNCERTAIN("Niepewne", "Uncertain"),
    STARRED("Zachowane", "Kept"),
    FALSE("Fałszywe", "False");

    val label: String get() = tr(pl, en)
}

private fun Filter.accepts(e: SnoreEventEntity) = when (this) {
    Filter.SNORING -> e.isSnoring
    Filter.BREATHING -> e.isBreathing
    Filter.UNCERTAIN -> e.isUncertain
    Filter.STARRED -> e.starred
    Filter.FALSE -> e.falsePositive
}

@Composable
fun EventsScreen(
    repo: NightRepository,
    events: List<SnoreEventEntity>,
    health: NightHealth,
    player: ClipPlayer,
    onBack: () -> Unit,
    onChanged: () -> Unit,
    onAnalyze: (SnoreEventEntity) -> Unit,
    onSave: (SnoreEventEntity) -> Unit,
    onShare: (SnoreEventEntity) -> Unit,
    backLabel: String = tr("‹ Raport", "‹ Report"),
    title: String = tr("Nagrania chrapania", "Snoring clips"),
) {
    val scope = rememberCoroutineScope()
    var filter by rememberSaveable { mutableStateOf(Filter.SNORING) }
    var pendingDelete by remember { mutableStateOf<SnoreEventEntity?>(null) }
    val shown = events.filter { filter.accepts(it) }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            TextButton(onClick = {
                player.stop()
                onBack()
            }) { Text(backLabel) }
        }
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Filter.entries.forEach { f ->
                val n = events.count { f.accepts(it) }
                FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text("${f.label} $n") })
            }
        }
        if (filter == Filter.BREATHING && shown.isNotEmpty()) {
            Text(
                tr("Model wyraźnie słyszał te dźwięki, ale oddech wygrywał z chrapaniem częściej, niż pozwala granica. Nie liczą się do wyniku. Jeśli któryś to jednak chrapanie, oceń go: granica dopasuje się do Twoich ocen.", "The model heard these sounds clearly, but breathing beat snoring more often than the boundary allows. They do not count towards the score. If one of them is snoring after all, rate it: the boundary adapts to your ratings."),
                color = Palette.mutedForeground,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }
        if (filter == Filter.UNCERTAIN && shown.isNotEmpty()) {
            Text(
                tr("Dźwięki, które przeszły przez bramkę, ale model nie był pewny, że to chrapanie. Nie liczą się do wyniku. Po 7 dniach znikają, chyba że je zachowasz.", "Sounds that crossed the threshold, but the model was not sure they were snoring. They do not count towards the score. They disappear after 7 days unless you keep them."),
                color = Palette.mutedForeground,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }
        if (shown.isEmpty()) {
            Text(tr("Brak nagrań w tym widoku.", "No clips in this view."), color = Palette.mutedForeground)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(shown, key = { it.id }) { event ->
                val file = repo.clipFile(event)
                Card(colors = CardDefaults.cardColors(containerColor = Palette.card)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(timeLabel(event.startMs) + if (event.starred) "  ★" else "", style = MaterialTheme.typography.titleMedium)
                        Text(eventFacts(event, health).joinToString(" · "), color = Palette.mutedForeground, style = MaterialTheme.typography.bodySmall)
                        boundaryLine(event)?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        // Two rows: five actions in one line do not fit a phone and wrap letter by letter.
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            PlayButton(event, file, player)
                            OutlinedButton(onClick = {
                                player.stop()
                                onAnalyze(event)
                            }, enabled = file != null) { Text(tr("Analiza", "Analysis")) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            TextButton(onClick = { scope.launch { repo.setStarred(event, !event.starred); onChanged() } }) {
                                Text(if (event.starred) tr("Odepnij", "Unpin") else tr("Zachowaj", "Keep"))
                            }
                            TextButton(onClick = { scope.launch { repo.setFalsePositive(event, !event.falsePositive); onChanged() } }) {
                                Text(if (event.falsePositive) tr("Przywróć", "Restore") else tr("Fałszywy", "False"))
                            }
                            MoreMenu(
                                hasFile = file != null,
                                onSave = { onSave(event) },
                                onShare = { onShare(event) },
                                onDelete = { pendingDelete = event },
                            )
                        }
                        LabelRow(event) { label -> scope.launch { repo.setUserLabel(event, label); onChanged() } }
                        if (player.playingId == event.id) {
                            LinearProgressIndicator(progress = { player.progress }, modifier = Modifier.fillMaxWidth(), color = Palette.primary, trackColor = Palette.border)
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { event ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(tr("Usunąć nagranie?", "Delete the clip?")) },
            text = { Text(tr("Epizod o ${timeLabel(event.startMs)} i jego plik audio zostaną usunięte. Tej operacji nie można cofnąć.", "The episode at ${timeLabel(event.startMs)} and its audio file will be deleted. This cannot be undone.")) },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    if (player.playingId == event.id) player.stop()
                    scope.launch { repo.delete(event); onChanged() }
                }) { Text(tr("Usuń", "Delete"), color = Palette.destructive) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(tr("Anuluj", "Cancel")) } },
        )
    }
}

/** Less frequent actions behind one button, so a row of actions fits a phone screen. */
@Composable
private fun MoreMenu(hasFile: Boolean, onSave: () -> Unit, onShare: () -> Unit, onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }) { Text(tr("Więcej", "More")) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(tr("Udostępnij", "Share")) }, enabled = hasFile, onClick = { open = false; onShare() })
            DropdownMenuItem(text = { Text(tr("Zapisz w plikach", "Save to files")) }, enabled = hasFile, onClick = { open = false; onSave() })
            DropdownMenuItem(text = { Text(tr("Usuń", "Delete"), color = Palette.destructive) }, onClick = { open = false; onDelete() })
        }
    }
}

/** "Is it snoring or breathing?": the sleeper's answer moves the boundary for every night. */
@Composable
private fun LabelRow(event: SnoreEventEntity, onLabel: (String?) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text(tr("To:", "This is:"), style = MaterialTheme.typography.bodySmall, color = Palette.mutedForeground)
        FilterChip(
            selected = event.userLabel == LABEL_SNORING,
            onClick = { onLabel(if (event.userLabel == LABEL_SNORING) null else LABEL_SNORING) },
            label = { Text(tr("chrapanie", "snoring")) },
        )
        FilterChip(
            selected = event.userLabel == LABEL_BREATHING,
            onClick = { onLabel(if (event.userLabel == LABEL_BREATHING) null else LABEL_BREATHING) },
            label = { Text(tr("oddech", "breathing")) },
        )
    }
}
