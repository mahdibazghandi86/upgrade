package ir.vandad.upgrade.reminder

import android.app.AlarmManager
import android.content.Context
import ir.vandad.upgrade.data.local.entity.TaskEntity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

/** AlarmManager scheduling tests with the Robolectric shadow. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReminderSchedulerTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val alarmManager: AlarmManager = context.getSystemService(AlarmManager::class.java)
    private val shadowAlarm = shadowOf(alarmManager)
    private val scheduler = ReminderScheduler(context)

    @After
    fun restoreExactAlarmPermission() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    private fun task(
        id: Long,
        reminderAt: Long?,
        completed: Boolean = false,
    ) = TaskEntity(
        id = id,
        title = "تسک یادآوری",
        dueDateEpochDay = null,
        reminderAtMillis = reminderAt,
        isCompleted = completed,
        createdAt = 0,
        updatedAt = 0,
    )

    @Test
    fun futureReminderSchedulesOneAlarmWithTaskRequestCode() {
        val reminderAt = System.currentTimeMillis() + 3_600_000L
        scheduler.schedule(task(42, reminderAt))
        val alarms = shadowAlarm.scheduledAlarms
        assertEquals(1, alarms.size)
        assertEquals(reminderAt, alarms.first().triggerAtTime)
        assertEquals(AlarmManager.RTC_WAKEUP, alarms.first().type)
        assertEquals(42, shadowOf(alarms.first().operation).requestCode)
    }

    @Test
    fun fallbackWhenExactAlarmsAreNotAllowedStillSchedules() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        val reminderAt = System.currentTimeMillis() + 3_600_000L
        scheduler.schedule(task(7, reminderAt))
        val alarms = shadowAlarm.scheduledAlarms
        assertEquals(1, alarms.size)
        assertEquals(reminderAt, alarms.first().triggerAtTime)
    }

    @Test
    fun exactAlarmPathWhenAllowedSchedulesOneAlarm() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val reminderAt = System.currentTimeMillis() + 3_600_000L
        scheduler.schedule(task(8, reminderAt))
        val alarms = shadowAlarm.scheduledAlarms
        assertEquals(1, alarms.size)
        assertEquals(reminderAt, alarms.first().triggerAtTime)
    }

    @Test
    fun reschedulingReplacesTheOldAlarm() {
        val first = System.currentTimeMillis() + 3_600_000L
        val second = System.currentTimeMillis() + 7_200_000L
        scheduler.schedule(task(9, first))
        scheduler.schedule(task(9, second))
        val alarms = shadowAlarm.scheduledAlarms
        assertEquals(1, alarms.size)
        assertEquals(second, alarms.first().triggerAtTime)
    }

    @Test
    fun cancelRemovesTheAlarm() {
        scheduler.schedule(task(10, System.currentTimeMillis() + 3_600_000L))
        assertTrue(shadowAlarm.scheduledAlarms.isNotEmpty())
        scheduler.cancel(10)
        assertTrue(shadowAlarm.scheduledAlarms.isEmpty())
    }

    @Test
    fun completedTaskDoesNotScheduleAnAlarm() {
        scheduler.schedule(task(11, System.currentTimeMillis() + 3_600_000L, completed = true))
        assertTrue(shadowAlarm.scheduledAlarms.isEmpty())
    }

    @Test
    fun passedReminderOfNonRecurringTaskDoesNotScheduleAnAlarm() {
        scheduler.schedule(task(12, System.currentTimeMillis() - 3_600_000L))
        assertTrue(shadowAlarm.scheduledAlarms.isEmpty())
    }
}
