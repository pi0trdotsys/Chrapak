package app.chrapak

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

/**
 * The language of the app: the phone's (Polish on a Polish phone, English on any other) or the one picked in
 * Settings. From Android 13 the system keeps the choice, so it also shows in the phone's settings; on older
 * versions the app keeps it itself.
 */
object AppLanguage {
    private const val PREFS = "app_language"
    private const val KEY = "language"

    private val polishState = MutableStateFlow(true)

    /** Whether to show Polish texts. */
    val polish: StateFlow<Boolean> = polishState

    /** The language of dates and numbers: always the same as that of the texts. */
    val locale: Locale
        get() = if (polishState.value) Locale.forLanguageTag("pl-PL") else Locale.UK

    /** The picked language ("pl", "en"), or null when the app follows the phone. */
    fun chosen(context: Context): String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val own = context.getSystemService(LocaleManager::class.java).applicationLocales
            if (own.isEmpty) null else if (own[0].language == "pl") "pl" else "en"
        } else {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        }

    /** Sets the language. From Android 13 the system redraws the screen; before that the caller has to `recreate()`. */
    fun choose(context: Context, tag: String?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java).applicationLocales =
                if (tag == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        } else {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, tag).apply()
        }
        refresh(context, tag)
    }

    fun refresh(context: Context, chosen: String? = chosen(context)) {
        polishState.value = (chosen ?: phoneLanguage(context)) == "pl"
    }

    /** The phone's language; from Android 13 the system is asked, because this process may still use the one picked before. */
    private fun phoneLanguage(context: Context): String {
        val system = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { context.getSystemService(LocaleManager::class.java).systemLocales[0] }.getOrNull()
        } else {
            null
        }
        return (system ?: Resources.getSystem().configuration.locales[0]).language
    }

    /** Before Android 13: also string resources and what Android itself draws, such as the clock, in the picked language. */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val tag = chosen(base) ?: return base
        val config = Configuration(base.resources.configuration)
        config.setLocale(Locale.forLanguageTag(tag))
        return base.createConfigurationContext(config)
    }

    /** Only for tests. */
    internal fun setForTest(polish: Boolean) {
        polishState.value = polish
    }
}

/** A text for the user in both languages. Without one of them the code does not compile. */
fun tr(pl: String, en: String): String = if (AppLanguage.polish.value) pl else en

/** English noun with its number: `counted(1, "episode", "episodes")`. The Polish forms are in [app.chrapak.ui.plural]. */
fun counted(n: Int, one: String, other: String): String = if (n == 1) "1 $one" else "$n $other"
