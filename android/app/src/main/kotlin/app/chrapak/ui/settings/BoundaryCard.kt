package app.chrapak.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.chrapak.counted
import app.chrapak.data.NightRepository
import app.chrapak.data.SnoreBoundary
import app.chrapak.tr
import app.chrapak.ui.plural
import app.chrapak.ui.theme.Palette
import kotlin.math.roundToInt

/**
 * Where the line between loud breathing and snoring is, and why: the default, or the sleeper's
 * own labels. Opening the screen fits it again, so it always matches the labels in the database.
 */
@Composable
fun BoundaryCard(repo: NightRepository) {
    val fit by produceState<SnoreBoundary.Fit?>(null) { value = repo.refitBoundary() }
    Card(colors = CardDefaults.cardColors(containerColor = Palette.card)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr("Chrapanie czy głośny oddech", "Snoring or loud breathing"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                tr("Model ocenia osobno „chrapanie” i „oddech”, a przy głośnym oddechu obie oceny rosną razem. Dlatego liczy się, która wygrywa: epizod jest chrapaniem, gdy chrapanie wygrało z oddechem w co najmniej tylu sekundach, ile wynosi granica. Pozostałe wyraźne dźwięki to głośny oddech: widać go w Raporcie, ale nie liczy się do wyniku.", "The model scores “snoring” and “breathing” separately, and with loud breathing both scores rise together. So what counts is which one wins: an episode is snoring when snoring beat breathing in at least as many seconds as the boundary says. Other clear sounds are loud breathing: the Report shows them, but they do not count towards the score."),
                color = Palette.mutedForeground,
                style = MaterialTheme.typography.bodySmall,
            )
            val f = fit
            if (f == null) {
                Text(tr("Wczytuję…", "Loading…"), color = Palette.mutedForeground)
            } else {
                Text(tr("Granica: ${(f.share * 100).roundToInt()}% sekund", "Boundary: ${(f.share * 100).roundToInt()}% of seconds"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                val labels = f.snoringLabels + f.breathingLabels
                Text(
                    if (f.fromLabels) {
                        tr(
                            "Dopasowana do Twoich $labels ${plural(labels, "oceny", "ocen", "ocen")} (chrapanie: ${f.snoringLabels}, oddech: ${f.breathingLabels})",
                            "Fitted to your ${counted(labels, "rating", "ratings")} (snoring: ${f.snoringLabels}, breathing: ${f.breathingLabels})",
                        ) +
                            if (f.misfits == 0) tr(". Wszystkie się z nią zgadzają.", ". All of them agree with it.") else tr(". Nie pasuje ${f.misfits}: tych dźwięków nie da się rozdzielić samym modelem.", ". ${f.misfits} do not fit: the model alone cannot tell these sounds apart.")
                    } else {
                        tr("Domyślna, sprawdzona na nocy z 17.12. Oceń co najmniej ${SnoreBoundary.MIN_LABELS} nagrania (w Nagraniach: „To: chrapanie” albo „To: oddech”), a granica dopasuje się do Ciebie.", "The default, checked on the night of 17 December. Rate at least ${SnoreBoundary.MIN_LABELS} recordings (in Recordings: “This is: snoring” or “This is: breathing”) and the boundary will adapt to you.") +
                            if (labels > 0) tr(" Masz $labels.", " You have $labels.") else ""
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
