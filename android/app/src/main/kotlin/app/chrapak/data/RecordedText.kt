package app.chrapak.data

import app.chrapak.AppLanguage

/**
 * Reasons and errors are saved with the night as Polish text and recognised by it later (see [SessionLog]), so what
 * is stored never changes. This is the English for the screen; anything unknown is shown as it was recorded.
 */
private val ENGLISH = mapOf(
    // Why listening started and ended.
    "drzemka" to "nap",
    "okno" to "schedule",
    "ręcznie" to "by hand",
    "zatrzymany" to "stopped",
    "koniec okna" to "end of the schedule",
    "czuwanie wyłączone" to "standby turned off",
    "limit czasu" to "time limit",
    "przerwany" to "interrupted",
    "koniec drzemki (ekran włączony)" to "end of the nap (screen on)",
    "drzemka odwołana" to "nap called off",
    // Microphone.
    "nie da się otworzyć mikrofonu" to "the microphone cannot be opened",
    "Mikrofon niedostępny od ponad 30 minut." to "The microphone has been unavailable for over 30 minutes.",
    "Nie udało się zainicjować mikrofonu." to "Could not start the microphone.",
    // What the phone was used for.
    "ekran" to "screen",
    "odtwarzanie" to "playback",
    "rozmowa" to "call",
    // Verdicts on episodes.
    "telefon w użyciu" to "phone in use",
    "brak modelu" to "no model",
    "mowa, telewizja lub muzyka" to "speech, television or music",
    "model nie słyszy chrapania" to "the model hears no snoring",
    "za krótko, by rozstrzygnąć" to "too short to tell",
    "model rozpoznał chrapanie" to "the model recognised snoring",
    "słabe chrapanie w rytmie oddechu" to "faint snoring in the rhythm of breathing",
    "głośny oddech" to "loud breathing",
    "niepewne" to "uncertain",
    "model i rytm oddechu się zgadzają" to "the model and the breathing rhythm agree",
    "rytmiczne bursty jak oddech" to "rhythmic bursts like breathing",
    "model nie był pewny i brak rytmu" to "the model was not sure and there was no rhythm",
    "brak modelu i brak rytmu" to "no model and no rhythm",
)

private val ENGLISH_PATTERNS = listOf(
    Regex("(.+) po (\\d+) min") to { m: MatchResult -> "${english(m.groupValues[1])} after ${m.groupValues[2]} min" },
    Regex("błąd odczytu mikrofonu \\(kod (-?\\d+)\\)") to { m: MatchResult -> "microphone read error (code ${m.groupValues[1]})" },
    Regex("mikrofon wrócił po (\\d+) s") to { m: MatchResult -> "the microphone came back after ${m.groupValues[1]} s" },
    Regex("Mikrofon niedostępny od ponad 30 minut \\(kod (-?\\d+)\\)\\.") to
        { m: MatchResult -> "The microphone has been unavailable for over 30 minutes (code ${m.groupValues[1]})." },
    Regex("błąd: (.+)") to { m: MatchResult -> "error: ${english(m.groupValues[1])}" },
)

private fun english(stored: String): String =
    ENGLISH[stored]
        ?: ENGLISH_PATTERNS.firstNotNullOfOrNull { (pattern, say) -> pattern.matchEntire(stored)?.let(say) }
        ?: stored

/** A stored reason or error in the language of the app. */
fun recordedText(stored: String): String = if (AppLanguage.polish.value) stored else english(stored)
