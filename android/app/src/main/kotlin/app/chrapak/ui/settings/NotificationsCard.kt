package app.chrapak.ui.settings

import android.widget.Toast
import app.chrapak.schedule.PrepReminderNotifier
import androidx.compose.material3.TextButton
import android.provider.Settings
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.chrapak.schedule.AutoListenPrefs
import app.chrapak.schedule.AutoListenScheduler
import app.chrapak.schedule.NotificationPrefs
import app.chrapak.schedule.WeeklyDigestNotifier
import app.chrapak.tr
import app.chrapak.ui.theme.Palette
import kotlinx.coroutines.launch

/**
 * Which notifications the app may send. The night's summary is the only one that arrives without
 * asking; the weekly digest and the evening reminder are opt-out and can be tried on the spot.
 */
@Composable
fun NotificationsCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var summaryOn by remember { mutableStateOf(AutoListenPrefs.summaryOn(context)) }
    var digestOn by remember { mutableStateOf(!NotificationPrefs.digestOff(context)) }
    var prepOn by remember { mutableStateOf(!NotificationPrefs.prepOff(context)) }
    var sending by remember { mutableStateOf(false) }
    // Read again whenever the screen comes back, e.g. from the system's DND access page.
    var dndAccess by remember { mutableStateOf(PrepReminderNotifier.canBypassDnd(context)) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) dndAccess = PrepReminderNotifier.canBypassDnd(context)
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }

    Card(colors = CardDefaults.cardColors(containerColor = Palette.card)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(tr("Powiadomienia", "Notifications"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                tr("Wszystkie są lokalne: nic nie wychodzi z telefonu. Możesz je wyłączyć tutaj albo w systemowych ustawieniach Androida.", "All of them are local: nothing leaves the phone. You can turn them off here or in the Android settings."),
                color = Palette.mutedForeground,
                style = MaterialTheme.typography.bodySmall,
            )

            Toggle(
                label = tr("Podsumowanie po nocy", "Summary after the night"),
                checked = summaryOn,
                onChange = {
                    summaryOn = it
                    AutoListenPrefs.setSummaryOn(context, it)
                },
            )
            Text(
                tr("Po zakończeniu nasłuchu: ile chrapania, kiedy najwięcej, najdłuższy epizod, głośny oddech osobno, wynik i porównanie z poprzednią nocą. Przychodzi po cichu, a gdy rano pierwszy raz odblokujesz telefon, pokazuje się jako baner.", "When listening ends: how much snoring and when the most, the longest episode, loud breathing apart, the score and how it compares with the night before. It arrives silently and shows as a banner when you first unlock the phone in the morning."),
                color = Palette.mutedForeground,
                style = MaterialTheme.typography.bodySmall,
            )

            Toggle(
                label = tr("Tygodniowe podsumowanie (niedziela 10:00)", "Weekly summary (Sunday 10:00)"),
                checked = digestOn,
                onChange = {
                    digestOn = it
                    NotificationPrefs.setDigestOff(context, !it)
                    AutoListenScheduler.reschedule(context)
                },
            )
            Text(
                tr("Liczba nocy, średni wynik, porównanie z poprzednim tygodniem i najgorsza noc. Działa też bez włączonego czuwania.", "The number of nights, the average score, how it compares with the week before, and the worst night. Works without standby too."),
                color = Palette.mutedForeground,
                style = MaterialTheme.typography.bodySmall,
            )

            Toggle(
                label = tr("Alarm: podłącz ładowarkę", "Alarm: plug in the charger"),
                checked = prepOn,
                onChange = {
                    prepOn = it
                    NotificationPrefs.setPrepOff(context, !it)
                    AutoListenScheduler.reschedule(context)
                },
            )
            Text(
                tr("30 minut przed startem nasłuchu, gdy telefon nie jest ładowany: powiadomienie krytyczne z dźwiękiem alarmu (słychać go też w trybie cichym) i wibracją, którego nie da się odsunąć. Powtarza się co 10 minut do startu nasłuchu i znika samo po podłączeniu ładowarki. Przycisk „Nie dziś” wycisza je do rana.", "30 minutes before listening starts, when the phone is not charging: a critical notification with the alarm sound (heard even in silent mode) and vibration that cannot be swiped away. It repeats every 10 minutes until listening starts and disappears once you plug in the charger. “Not today” silences it until the morning."),
                color = Palette.mutedForeground,
                style = MaterialTheme.typography.bodySmall,
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    if (dndAccess) tr("Przebija tryb Nie przeszkadzać.", "Gets through Do Not Disturb.") else tr("W trybie Nie przeszkadzać alarm będzie wyciszony.", "Do Not Disturb will silence the alarm."),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (dndAccess) Palette.teal else Palette.amber,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                }) { Text(if (dndAccess) tr("Zmień", "Change") else tr("Zezwól", "Allow")) }
            }
            OutlinedButton(
                onClick = { PrepReminderNotifier.post(context, repeat = true) },
                modifier = Modifier.fillMaxWidth(),
                enabled = prepOn,
            ) { Text(tr("Sprawdź alarm o ładowarce", "Test the charger alarm")) }

            OutlinedButton(
                onClick = {
                    sending = true
                    scope.launch {
                        val shown = runCatching { WeeklyDigestNotifier.post(context) }.getOrDefault(false)
                        sending = false
                        Toast.makeText(
                            context,
                            if (shown) tr("Wysłano podsumowanie", "Summary sent") else tr("Brak nocy z ostatniego tygodnia", "No nights in the last week"),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !sending,
            ) { Text(if (sending) tr("Wysyłam…", "Sending…") else tr("Wyślij podsumowanie testowe", "Send a test summary")) }
        }
    }
}

/** One switch with a label, used for every notification toggle so they line up. */
@Composable
private fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}