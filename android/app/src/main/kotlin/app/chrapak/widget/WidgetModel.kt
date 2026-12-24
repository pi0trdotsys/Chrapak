package app.chrapak.widget

import app.chrapak.counted
import app.chrapak.schedule.ScheduleMath
import app.chrapak.tr
import app.chrapak.ui.plural

/** What the home screen widget is telling the user. */
enum class WidgetState { LISTENING, STANDBY, NEEDS_OPEN, OFF }

/**
 * The words on the widget. [short] is for the 1x1 size, where only one short word fits;
 * [title] and [subtitle] are for 2x1.
 */
data class WidgetContent(val state: WidgetState, val title: String, val subtitle: String, val short: String)

/** Maps the app's state to widget text. Pure, so the wording and the odd cases are tested. */
object WidgetModel {
    fun content(
        listening: Boolean,
        /** A nap was guessed and is being checked; the widget says so instead of claiming a nap. */
        checkingNap: Boolean = false,
        /** The standby service is alive in this process. */
        standbyRunning: Boolean,
        /** The user switched standby on, whether or not the service survived. */
        standbyWanted: Boolean,
        sinceMs: Long?,
        events: Int,
        nowMs: Long,
        scheduleOn: Boolean,
        startMin: Int,
    ): WidgetContent = when {
        listening && checkingNap -> WidgetContent(WidgetState.LISTENING, tr("Sprawdzam", "Checking"), tr("czy to drzemka", "if it is a nap"), tr("Sprawdzam", "Checking"))
        listening -> {
            val elapsed = sinceMs?.let { minutesLabel(nowMs - it) }.orEmpty()
            WidgetContent(
                WidgetState.LISTENING,
                title = tr("Nasłuch", "Listening"),
                subtitle = listOf(elapsed, episodes(events)).filter { it.isNotEmpty() }.joinToString(" · "),
                short = shortElapsed(sinceMs?.let { nowMs - it } ?: 0L),
            )
        }
        standbyRunning -> WidgetContent(
            WidgetState.STANDBY,
            title = tr("Czuwam", "Standby"),
            subtitle = if (scheduleOn) tr("Start o ${ScheduleMath.format(startMin)}", "Starts at ${ScheduleMath.format(startMin)}") else tr("Start ręczny", "Manual start"),
            short = tr("Czuwam", "Standby"),
        )
        standbyWanted -> WidgetContent(WidgetState.NEEDS_OPEN, tr("Czuwanie przerwane", "Standby stopped"), tr("Otwórz aplikację", "Open the app"), tr("Otwórz", "Open"))
        else -> WidgetContent(WidgetState.OFF, tr("Wyłączony", "Off"), tr("Dotknij, aby otworzyć", "Tap to open"), tr("Wyłączony", "Off"))
    }

    /** "7 min" or "1 h 23 min": minutes are enough, the widget refreshes about once a minute. */
    fun minutesLabel(ms: Long): String {
        val minutes = (ms / 60_000).coerceAtLeast(0)
        return if (minutes < 60) "$minutes min" else "${minutes / 60} h ${minutes % 60} min"
    }

    /** "1:23" for the small widget. */
    fun shortElapsed(ms: Long): String {
        val minutes = (ms / 60_000).coerceAtLeast(0)
        return "%d:%02d".format(minutes / 60, minutes % 60)
    }

    private fun episodes(n: Int) = when {
        n == 0 -> tr("cicho", "quiet")
        else -> tr("$n ${plural(n, "epizod", "epizody", "epizodów")}", counted(n, "episode", "episodes"))
    }
}
