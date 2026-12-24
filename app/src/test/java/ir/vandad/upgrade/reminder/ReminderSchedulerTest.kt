package ir.vandad.upgrade.reminder

import android.app.AlarmManager
import android.content.Context
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.ReminderMode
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
import java.time.LocalDate
import java.time.ZoneId

/** AlarmManager scheduling tests with the Robolectric shadow. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReminderSchedulerTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val alarmManager: AlarmManager = context.getSystemService(AlarmManager::class.java)
    private val shadowAlarm = shadowOf(alarmManager)
    private val scheduler = ReminderScheduler(context)
    private val zone: ZoneId = ZoneId.systemDefault()

    @After
    fun restoreExactAlarmPermission() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    private fun task(
        id: Long,
        reminderAt: Long?,
        completed: Boolean = false,
        mode: ReminderMode = ReminderMode.ONCE,
        times: String = "",
        dueDate: LocalDate? = null,
    ) = TaskEntity(
        id = id,
        title = "تسک یادآوری",
        dueDateEpochDay = dueDate?.toEpochDay(),
        reminderAtMillis = reminderAt,
        reminderMode = mode,
        reminderTimes = times,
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
        assertEquals(ReminderScheduler.requestCode(42, 0), shadowOf(alarms.first().operation).requestCode)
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

    @Test
    fun multipleTimesScheduleOneAlarmPerTimeWithSeparateRequestCodes() {
        val day = LocalDate.now().plusDays(2)
        val now = LocalDate.now().atStartOfDay(zone).toInstant().toEpochMilli()
        val time = day.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
        val multiple = task(
            id = 20,
            reminderAt = time,
            mode = ReminderMode.MULTIPLE,
            times = "540,840,1200",
            dueDate = day,
        )
        scheduler.schedule(multiple, nowMillis = now)
        val alarms = shadowAlarm.scheduledAlarms
        assertEquals(3, alarms.size)
        val requestCodes = alarms.map { shadowOf(it.operation).requestCode }.toSet()
        assertEquals(3, requestCodes.size)
        assertEquals(
            setOf(
                ReminderScheduler.requestCode(20, 0),
                ReminderScheduler.requestCode(20, 1),
                ReminderScheduler.requestCode(20, 2),
            ),
            requestCodes,
        )
        assertEquals(
            listOf(9, 14, 20).map { hour -> day.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli() }.sorted(),
            alarms.map { it.triggerAtTime }.sorted(),
        )
    }

    @Test
    fun reschedulingMultipleTimesReplacesAllOldAlarms() {
        val day = LocalDate.now().plusDays(2)
        val now = LocalDate.now().atStartOfDay(zone).toInstant().toEpochMilli()
        val time = day.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
        val multiple = task(
            id = 21,
            reminderAt = time,
            mode = ReminderMode.MULTIPLE,
            times = "540,840",
            dueDate = day,
        )
        scheduler.schedule(multiple, nowMillis = now)
        scheduler.schedule(multiple.copy(reminderTimes = "540,840,1200"), nowMillis = now)
        val alarms = shadowAlarm.scheduledAlarms
        assertEquals(3, alarms.size)
        assertEquals(3, alarms.map { shadowOf(it.operation).requestCode }.toSet().size)
    }

    @Test
    fun cancelRemovesAllAlarmsOfMultipleTimes() {
        val day = LocalDate.now().plusDays(2)
        val now = LocalDate.now().atStartOfDay(zone).toInstant().toEpochMilli()
        val time = day.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
        val multiple = task(
            id = 22,
            reminderAt = time,
            mode = ReminderMode.MULTIPLE,
            times = "540,840",
            dueDate = day,
        )
        scheduler.schedule(multiple, nowMillis = now)
        assertEquals(2, shadowAlarm.scheduledAlarms.size)
        scheduler.cancel(22)
        assertTrue(shadowAlarm.scheduledAlarms.isEmpty())
    }

    @Test
    fun dailyReminderSchedulesOneAlarmForNextAllowedDay() {
        val today = LocalDate.now()
        val now = today.atStartOfDay(zone).toInstant().toEpochMilli()
        // Anchor yesterday at 08:00; daily reminder has to move to today or tomorrow 08:00.
        val yesterday = today.minusDays(1)
        val reminderAt = yesterday.atTime(8, 0).atZone(zone).toInstant().toEpochMilli()
        scheduler.schedule(
            task(23, reminderAt, mode = ReminderMode.DAILY, dueDate = yesterday),
            nowMillis = now,
        )
        val alarms = shadowAlarm.scheduledAlarms
        assertEquals(1, alarms.size)
        val expected = today.atTime(8, 0).atZone(zone).toInstant().toEpochMilli()
        val tomorrow = today.plusDays(1).atTime(8, 0).atZone(zone).toInstant().toEpochMilli()
        assertTrue(alarms.first().triggerAtTime == expected || alarms.first().triggerAtTime == tomorrow)
    }
}
