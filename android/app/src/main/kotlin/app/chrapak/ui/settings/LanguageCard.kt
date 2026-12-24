package app.chrapak.ui.settings

import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.chrapak.AppLanguage
import app.chrapak.tr
import app.chrapak.ui.theme.Palette

/** The phone's language, Polish or English. The title is in both, so it can be found from the wrong one. */
@Composable
fun LanguageCard() {
    val context = LocalContext.current
    val activity = LocalActivity.current
    var chosen by remember { mutableStateOf(AppLanguage.chosen(context)) }
    Card(colors = CardDefaults.cardColors(containerColor = Palette.card)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(tr("Język · Language", "Language · Język"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            listOf(null to tr("Jak w telefonie", "Same as the phone"), "pl" to "Polski", "en" to "English").forEach { (tag, label) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .selectable(selected = chosen == tag, role = Role.RadioButton) {
                            chosen = tag
                            AppLanguage.choose(context, tag)
                            // From Android 13 the system redraws the screen itself.
                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) activity?.recreate()
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RadioButton(selected = chosen == tag, onClick = null)
                    Text(label)
                }
            }
        }
    }
}
