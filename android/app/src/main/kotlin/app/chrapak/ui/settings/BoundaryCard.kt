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
import app.chrapak.data.NightRepository
import app.chrapak.data.SnoreBoundary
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
            Text("Chrapanie czy głośny oddech", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Model ocenia osobno „chrapanie” i „oddech”, a przy głośnym oddechu obie oceny rosną razem. Dlatego liczy się, która wygrywa: epizod jest chrapaniem, gdy chrapanie wygrało z oddechem w co najmniej tylu sekundach, ile wynosi granica. Pozostałe wyraźne dźwięki to głośny oddech: widać go w Raporcie, ale nie liczy się do wyniku.",
                color = Palette.mutedForeground,
                style = MaterialTheme.typography.bodySmall,
            )
            val f = fit
            if (f == null) {
                Text("Wczytuję…", color = Palette.mutedForeground)
            } else {
                Text("Granica: ${(f.share * 100).roundToInt()}% sekund", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                val labels = f.snoringLabels + f.breathingLabels
                Text(
                    if (f.fromLabels) {
                        "Dopasowana do Twoich $labels ${plural(labels, "oceny", "ocen", "ocen")} (chrapanie: ${f.snoringLabels}, oddech: ${f.breathingLabels})" +
                            if (f.misfits == 0) ". Wszystkie się z nią zgadzają." else ". Nie pasuje ${f.misfits}: tych dźwięków nie da się rozdzielić samym modelem."
                    } else {
                        "Domyślna, sprawdzona na nocy z 17.12. Oceń co najmniej ${SnoreBoundary.MIN_LABELS} nagrania (w Nagraniach: „To: chrapanie” albo „To: oddech”), a granica dopasuje się do Ciebie." +
                            if (labels > 0) " Masz $labels." else ""
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
