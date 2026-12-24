package app.chrapak

import app.chrapak.data.recordedText
import app.chrapak.detection.Sensitivity
import app.chrapak.schedule.SummaryNotifier
import app.chrapak.ui.className
import app.chrapak.ui.theme.ThemeChoice
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The app speaks Polish and English, and what it has already saved stays as it was. */
class LanguageTest {
    private val polishLetters = Regex("[ąćęłńóśźżĄĆĘŁŃÓŚŹŻ]")

    @After
    fun backToPolish() = AppLanguage.setForTest(polish = true)

    @Test
    fun savedReasonsAreTranslatedOnlyOnTheScreen() {
        val saved = listOf(
            "koniec okna", "limit czasu po 45 min", "błąd odczytu mikrofonu (kod -38)", "mikrofon wrócił po 60 s",
            "błąd: Mikrofon niedostępny od ponad 30 minut (kod -38).", "za krótko, by rozstrzygnąć",
        )
        saved.forEach { assertEquals(it, recordedText(it)) }
        AppLanguage.setForTest(polish = false)
        assertEquals(
            listOf(
                "end of the schedule", "time limit after 45 min", "microphone read error (code -38)", "the microphone came back after 60 s",
                "error: The microphone has been unavailable for over 30 minutes (code -38).", "too short to tell",
            ),
            saved.map(::recordedText),
        )
        assertEquals("java.io.IOException", recordedText("java.io.IOException"))
    }

    /** Without this action a widget of an app that is not running keeps the old language. */
    @Test
    fun widgetHearsAboutALanguageChange() {
        val widget = File("src/main/AndroidManifest.xml").readText().substringAfter("\".widget.StatusWidgetProvider\"").substringBefore("</receiver>")
        assertTrue(widget, "android.intent.action.LOCALE_CHANGED" in widget)
    }

    /** Every reason the detection can save has its English. */
    @Test
    fun everySavedReasonHasEnglish() {
        AppLanguage.setForTest(polish = false)
        val missing = sources("detection").filter { it.name != "DetectionPrefs.kt" }.flatMap { literals(it.readText()) }.filter { polishLetters.containsMatchIn(recordedText(it)) }
        assertEquals(emptyList<String>(), missing)
    }

    @Test
    fun choicesAndSoundsFollowTheLanguage() {
        assertEquals("Średnia", Sensitivity.MEDIUM.label)
        assertEquals("Chrapanie", className("Snoring"))
        AppLanguage.setForTest(polish = false)
        assertEquals("Medium", Sensitivity.MEDIUM.label)
        assertEquals("Snoring", className("Snoring"))
        assertTrue(SummaryNotifier.diagnosticText(clips = 1, dropped = 5).startsWith("Listen to 1 dropped sound in"))
        assertTrue(ThemeChoice.entries.none { polishLetters.containsMatchIn(it.label + it.description) })
    }

    /** `tr()` takes both languages; this test catches a Polish text written without it. */
    @Test
    fun polishTextStandsOnlyNextToEnglish() {
        // Saved as they are; [recordedText] translates them, and the test above checks that it can.
        val saved = Regex("\\b(LOW|MEDIUM|HIGH|SNORING|BREATHING|UNCERTAIN|STARRED|FALSE|NOC|RAPORT|NAGRANIA|USTAWIENIA)\\(\"[^\"]*\", \"[^\"]*\"|" +
            "\\b(SYSTEM|LIGHT|DARK|MATERIAL_YOU|EMBER|FOREST|OLED)\\(\"[^\"]*\" to \"[^\"]*\", \"[^\"]*\" to \"[^\"]*\"")
        AppLanguage.setForTest(polish = false)
        val missing = sources("")
            .filter { it.name !in listOf("RecordedText.kt", "ClassNames.kt") && "/update/" !in it.path }
            .flatMap { file -> literals(file.readText().replace(saved, "")).map { file.name to it } }
            .filter { (_, text) -> polishLetters.containsMatchIn(recordedText(text)) }
        assertEquals(emptyList<Pair<String, String>>(), missing)
    }

    private fun sources(folder: String) =
        File("src/main/kotlin/app/chrapak/$folder").walk().filter { it.extension == "kt" }.toList()

    /** Texts with Polish letters outside comments and `tr(…)`. */
    private fun literals(source: String): List<String> {
        val code = source
            .replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
            .replace(Regex("(?m)^\\s*//.*$|\\s// .*$"), "")
            .replace(Regex("Log\\.\\w\\(.*"), "")
            // Read only by developers: why the charger alarm stayed silent, and an error that goes to logcat.
            .replace(Regex("PrepDecision\\((true|false), \"[^\"]*\"|\"nagrywanie nie ruszyło\""), "")
        return Regex("\"([^\"\\n]*)\"").findAll(withoutPairs(code))
            .map { it.groupValues[1].replace(Regex("\\$\\{[^}]*\\}|\\$\\w+"), "1") }
            .filter { polishLetters.containsMatchIn(it) }.toList()
    }

    /** The code without its `tr(…)` calls and everything inside them. */
    private fun withoutPairs(code: String): String {
        val out = StringBuilder()
        var i = 0
        while (i < code.length) {
            val call = code.startsWith("tr(", i) && (i == 0 || !code[i - 1].isLetterOrDigit())
            if (!call) {
                out.append(code[i++])
                continue
            }
            var depth = 0
            i += 2
            do {
                if (code[i] == '(') depth++
                if (code[i] == ')') depth--
                i++
            } while (depth > 0 && i < code.length)
        }
        return out.toString()
    }
}
