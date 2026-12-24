package app.chrapak.ui.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import app.chrapak.AppLanguage
import app.chrapak.data.NightRepository
import app.chrapak.health.HealthConnectSource
import app.chrapak.health.NightHealth
import app.chrapak.health.HealthStatus
import app.chrapak.health.OriginSummary
import app.chrapak.service.ListeningState
import app.chrapak.tr
import app.chrapak.ui.report.Timeline
import app.chrapak.ui.theme.Palette
import app.chrapak.update.UpdateCard
import app.chrapak.update.UpdateTexts
import kotlinx.coroutines.flow.map

private const val DAY_MS = 24 * 60 * 60_000L

/** Settings for now: connecting Health Connect and showing which apps actually write data there. */
@Composable
fun SettingsScreen(health: HealthConnectSource, repo: NightRepository) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    val launcher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { refresh++ }
    val status = health.status()
    val granted by produceState(false, refresh) { value = health.hasPermissions() }
    val summary by produceState<List<OriginSummary>?>(null, refresh, granted) {
        val now = System.currentTimeMillis()
        value = if (granted) runCatching { health.summarize(now - 3 * DAY_MS, now) }.getOrDefault(emptyList()) else null
    }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Spacer(Modifier.height(8.dp))
        Text(tr("PO TWOJEMU", "YOUR WAY"), style = MaterialTheme.typography.labelSmall, color = Palette.mutedForeground)
        Text(tr("Ustawienia", "Settings"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        AutoListenCard()
        DetectionCard()
        BoundaryCard(repo)
        NotificationsCard()
        BatteryCard()
        LanguageCard()
        ThemeCard()
        WidgetCard()
        Card(colors = CardDefaults.cardColors(containerColor = Palette.card)) {
            val listening by remember { ListeningState.status.map { it.listening } }.collectAsState(false)
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                UpdateCard(Modifier, remember { UpdateTexts(AppLanguage.polish.value) })
                // The updater ignores its button while a night is being recorded, so the card says why.
                if (listening) {
                    Text(
                        tr("Trwa nasłuch. Nowe wersje można instalować dopiero po jego zakończeniu.", "Listening is on. New versions can be installed only when it ends."),
                        color = Palette.mutedForeground,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Palette.card)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("Źródła danych", "Data sources"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    tr("Chrapak czyta fazy snu, saturację i tętno z Health Connect, gdzie zapisują je aplikacje pierścienia i opaski. Tylko odczyt, dostęp możesz cofnąć w ustawieniach Health Connect.", "Chrapak reads sleep stages, blood oxygen and heart rate from Health Connect, where ring and band apps save them. It only reads, and you can revoke access in the Health Connect settings."),
                    color = Palette.mutedForeground,
                    style = MaterialTheme.typography.bodyMedium,
                )
                when {
                    status == HealthStatus.UNAVAILABLE -> Text(tr("Health Connect nie jest dostępny na tym telefonie.", "Health Connect is not available on this phone."), color = Palette.destructive)
                    status == HealthStatus.UPDATE_REQUIRED -> Text(tr("Zaktualizuj Health Connect w Sklepie Play.", "Update Health Connect in the Play Store."), color = Palette.destructive)
                    !granted -> Button(onClick = { launcher.launch(health.permissions) }, modifier = Modifier.fillMaxWidth()) { Text(tr("Połącz Health Connect", "Connect Health Connect")) }
                    else -> Text(tr("Połączono. Dostęp: sen, tętno, saturacja.", "Connected. Access: sleep, heart rate, blood oxygen."), color = Palette.teal)
                }
                OutlinedButton(
                    onClick = { context.startActivity(Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = status == HealthStatus.AVAILABLE,
                ) { Text(tr("Otwórz Health Connect", "Open Health Connect")) }
            }
        }

        if (granted) {
            Card(colors = CardDefaults.cardColors(containerColor = Palette.card)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Co jest w Health Connect (ostatnie 3 dni)", "What is in Health Connect (last 3 days)"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val list = summary
                    when {
                        list == null -> Text(tr("Wczytywanie…", "Loading…"), color = Palette.mutedForeground)
                        list.isEmpty() -> Text(
                            tr("Brak danych o śnie, tętnie i saturacji. Sprawdź w aplikacji RingConn lub Mi Fitness, czy synchronizacja z Health Connect jest włączona.", "No data on sleep, heart rate or blood oxygen. Check in the RingConn or Mi Fitness app that syncing with Health Connect is on."),
                            color = Palette.mutedForeground,
                        )
                        else -> list.forEach { o ->
                            Column {
                                Text(o.label, fontWeight = FontWeight.Bold)
                                Text(
                                    tr("sesje snu: ${o.sleepSessions} (fazy: ${o.stageSegments}) · tętno: ${o.heartRateSamples} · SpO₂: ${o.spo2Samples}", "sleep sessions: ${o.sleepSessions} (stages: ${o.stageSegments}) · heart rate: ${o.heartRateSamples} · SpO₂: ${o.spo2Samples}"),
                                    color = Palette.mutedForeground,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    tr(
                                        "opóźnienie zapisu (mediana): sen ${o.sleepLagMin ?: "–"} min · tętno ${o.heartRateLagMin ?: "–"} min · SpO₂ ${o.spo2LagMin ?: "–"} min · ostatni zapis ${o.lastWriteAgoMin ?: "–"} min temu",
                                        "writing delay (median): sleep ${o.sleepLagMin ?: "–"} min · heart rate ${o.heartRateLagMin ?: "–"} min · SpO₂ ${o.spo2LagMin ?: "–"} min · last write ${o.lastWriteAgoMin ?: "–"} min ago",
                                    ),
                                    color = Palette.mutedForeground,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                    OutlinedButton(onClick = { refresh++ }, modifier = Modifier.fillMaxWidth()) { Text(tr("Odśwież", "Refresh")) }
                }
            }
        }
        if (granted) {
            val now = remember(refresh) { System.currentTimeMillis() }
            val last24h by produceState<NightHealth?>(null, refresh, granted) { value = repo.healthBetween(now - DAY_MS, now) }
            Card(colors = CardDefaults.cardColors(containerColor = Palette.card)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Podgląd: ostatnie 24 godziny", "Preview: the last 24 hours"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(tr("Tak Raport zobaczy dane z pierścienia: fazy snu, saturację i tętno.", "This is how the Report will see the ring data: sleep stages, blood oxygen and heart rate."), color = Palette.mutedForeground, style = MaterialTheme.typography.bodySmall)
                    val data = last24h
                    if (data == null) Text(tr("Wczytywanie…", "Loading…"), color = Palette.mutedForeground)
                    else Timeline(now - DAY_MS, now, emptyList(), data, onEventTap = {}, connected = true)
                }
            }
        }
        StudioBadge(color = Palette.mutedForeground)
    }
}
