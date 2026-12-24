package app.chrapak.schedule

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import app.chrapak.service.ListeningService
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/** The charger alert against a real (shadowed) AlarmManager: the rules alone did not show it never repeated. */
@RunWith(RobolectricTestRunner::class)
class PrepAlarmTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    @Before
    fun standbyWithAWindowInTwentyFiveMinutes() {
        val nowMin = ScheduleMath.minuteOfDay(System.currentTimeMillis(), ZoneId.systemDefault())
        AutoListenPrefs.setArmed(context, true)
        AutoListenPrefs.setWindow(context, (nowMin + 25) % 1440, (nowMin + 500) % 1440)
    }

    private fun fire(action: String) = AutoListenReceiver().onReceive(context, Intent(action))

    private fun pendingRepeats() = shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms
        .filter { shadowOf(it.operation).savedIntent.action == AutoListenScheduler.ACTION_PREP_REPEAT }

    @Test
    fun `an unanswered alert is set to sound again in ten minutes`() {
        fire(AutoListenScheduler.ACTION_PREP)
        val inMs = pendingRepeats().single().triggerAtTime - System.currentTimeMillis()
        assertTrue("in $inMs ms", inMs in 9 * 60_000L..10 * 60_000L)
    }

    @Test
    fun `the five-minute watchdog does not silence the repeat`() {
        AutoListenScheduler.schedulePrepRepeat(context, System.currentTimeMillis() + 10 * 60_000L)
        fire(ListeningService.ACTION_WATCHDOG)
        assertEquals(1, pendingRepeats().size)
    }

    @Test
    fun `turning standby, the window or the reminder off ends the repeats`() {
        fun arm() = AutoListenScheduler.schedulePrepRepeat(context, System.currentTimeMillis() + 10 * 60_000L)
        arm()
        AutoListenScheduler.cancel(context)
        assertEquals(0, pendingRepeats().size)

        arm()
        NotificationPrefs.setPrepOff(context, true)
        AutoListenScheduler.reschedule(context)
        assertEquals(0, pendingRepeats().size)
        NotificationPrefs.setPrepOff(context, false)

        arm()
        AutoListenPrefs.setArmed(context, false)
        AutoListenScheduler.reschedule(context)
        assertEquals(0, pendingRepeats().size)
    }
}
