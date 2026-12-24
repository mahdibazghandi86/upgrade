package ir.vandad.upgrade.reminder

import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.RecurrenceType
import ir.vandad.upgrade.data.model.ReminderMode
import ir.vandad.upgrade.data.model.TaskRecurrence
import ir.vandad.upgrade.data.model.weekdaysToMask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderPlannerTest {

    private val zone = ZoneId.of("Asia/Tehran")
    private val today = LocalDate.of(2026, 12, 24) // Thursday

    private fun millis(date: LocalDate, hour: Int, minute: Int): Long =
        date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

    private fun task(
        reminderAt: Long?,
        dueDate: LocalDate? = today,
        completed: Boolean = false,
        deleted: Boolean = false,
        recurrence: TaskRecurrence = TaskRecurrence(),
        mode: ReminderMode = ReminderMode.ONCE,
        times: String = "",
    ) = TaskEntity(
        id = 1,
        title = "تسک",
        dueDateEpochDay = dueDate?.toEpochDay(),
        reminderAtMillis = reminderAt,
        reminderMode = mode,
        reminderTimes = times,
        isCompleted = completed,
        recurrence = recurrence,
        deletedAt = if (deleted) 1L else null,
        createdAt = 0,
        updatedAt = 0,
    )

    @Test
    fun futureReminderIsUsedAsIs() {
        val reminder = millis(today.plusDays(2), 9, 30)
        val now = millis(today, 10, 0)
        assertEquals(reminder, ReminderPlanner.nextTrigger(task(reminder), now, zone))
    }

    @Test
    fun todayTaskWithPassedTimeHasNoReminder() {
        val reminder = millis(today, 8, 0)
        val now = millis(today, 10, 0)
        assertNull(ReminderPlanner.nextTrigger(task(reminder), now, zone))
    }

    @Test
    fun todayTaskWithTimeStillAheadKeepsReminder() {
        val reminder = millis(today, 18, 45)
        val now = millis(today, 10, 0)
        assertEquals(reminder, ReminderPlanner.nextTrigger(task(reminder), now, zone))
    }

    @Test
    fun completedTaskHasNoReminder() {
        val reminder = millis(today.plusDays(1), 9, 0)
        val now = millis(today, 10, 0)
        assertNull(ReminderPlanner.nextTrigger(task(reminder, completed = true), now, zone))
    }

    @Test
    fun deletedTaskHasNoReminder() {
        val reminder = millis(today.plusDays(1), 9, 0)
        val now = millis(today, 10, 0)
        assertNull(ReminderPlanner.nextTrigger(task(reminder, deleted = true), now, zone))
    }

    @Test
    fun taskWithoutReminderTimeHasNoReminder() {
        val now = millis(today, 10, 0)
        assertNull(ReminderPlanner.nextTrigger(task(null, mode = ReminderMode.NONE), now, zone))
    }

    @Test
    fun modeNoneHasNoReminderEvenWithTime() {
        val reminder = millis(today.plusDays(1), 9, 0)
        val now = millis(today, 10, 0)
        assertNull(ReminderPlanner.nextTrigger(task(reminder, mode = ReminderMode.NONE), now, zone))
    }

    @Test
    fun passedReminderOfDailyTaskMovesToTomorrowSameTime() {
        val reminder = millis(today, 8, 0)
        val now = millis(today, 10, 0)
        val next = ReminderPlanner.nextTrigger(
            task(reminder, mode = ReminderMode.DAILY),
            now,
            zone,
        )
        assertEquals(millis(today.plusDays(1), 8, 0), next)
    }

    @Test
    fun dailyReminderStillAheadTodayFiresToday() {
        val reminder = millis(today, 18, 0)
        val now = millis(today, 10, 0)
        val next = ReminderPlanner.nextTrigger(
            task(reminder, mode = ReminderMode.DAILY),
            now,
            zone,
        )
        assertEquals(reminder, next)
    }

    @Test
    fun onceReminderDoesNotRepeatOnNextDay() {
        val reminder = millis(today, 8, 0)
        val now = millis(today, 10, 0)
        val once = task(
            reminder,
            mode = ReminderMode.ONCE,
            recurrence = TaskRecurrence(type = RecurrenceType.DAILY),
        )
        assertNull(ReminderPlanner.nextTrigger(once, now, zone))
    }

    @Test
    fun passedReminderOfWeeklyTaskMovesToNextChosenDaySameTime() {
        val reminder = millis(today, 8, 0) // Thursday
        val now = millis(today, 10, 0)
        val rule = TaskRecurrence(
            type = RecurrenceType.WEEKLY_DAYS,
            weekdaysMask = weekdaysToMask(setOf(DayOfWeek.SATURDAY, DayOfWeek.MONDAY)),
        )
        val next = ReminderPlanner.nextTrigger(task(reminder, mode = ReminderMode.DAILY, recurrence = rule), now, zone)
        // Next chosen day after Thursday is Saturday 26 December, same hour.
        assertEquals(millis(LocalDate.of(2026, 12, 26), 8, 0), next)
    }

    @Test
    fun weeklyTaskReminderOnlyFiresOnItsWeekday() {
        val rule = TaskRecurrence(
            type = RecurrenceType.WEEKLY_DAYS,
            weekdaysMask = weekdaysToMask(setOf(DayOfWeek.MONDAY)),
        )
        val reminder = millis(today, 9, 0)
        val now = millis(today, 10, 0) // Thursday
        val next = ReminderPlanner.nextTrigger(task(reminder, mode = ReminderMode.DAILY, recurrence = rule), now, zone)
        // Next Monday after Thursday 24 December 2026 is 28 December.
        assertEquals(millis(LocalDate.of(2026, 12, 28), 9, 0), next)
    }

    @Test
    fun recurringTaskAfterEndDateHasNoReminder() {
        val reminder = millis(today, 8, 0)
        val now = millis(today, 10, 0)
        val rule = TaskRecurrence(
            type = RecurrenceType.DAILY,
            endEpochDay = today.toEpochDay(),
        )
        assertNull(ReminderPlanner.nextTrigger(task(reminder, mode = ReminderMode.DAILY, recurrence = rule), now, zone))
    }

    @Test
    fun multipleTimesGiveOneTriggerPerSlot() {
        // 09:00, 14:00 and 19:00 on today; now is 10:00, so 09:00 moves to tomorrow.
        val reminder = millis(today, 9, 0)
        val now = millis(today, 10, 0)
        val multiple = task(
            reminder,
            mode = ReminderMode.MULTIPLE,
            times = "540,840,1140",
        )
        val triggers = ReminderPlanner.nextTriggers(multiple, now, zone)
        assertEquals(3, triggers.size)
        assertEquals(listOf(0, 1, 2), triggers.map { it.slot })
        assertEquals(millis(today.plusDays(1), 9, 0), triggers[0].atMillis)
        assertEquals(millis(today, 14, 0), triggers[1].atMillis)
        assertEquals(millis(today, 19, 0), triggers[2].atMillis)
    }

    @Test
    fun multipleTimesAllAheadFireOnTheSameDay() {
        val reminder = millis(today, 9, 0)
        val now = millis(today, 7, 0)
        val multiple = task(
            reminder,
            mode = ReminderMode.MULTIPLE,
            times = "1140,540,840", // unsorted input is sorted by time
        )
        val triggers = ReminderPlanner.nextTriggers(multiple, now, zone)
        assertEquals(
            listOf(
                millis(today, 9, 0),
                millis(today, 14, 0),
                millis(today, 19, 0),
            ),
            triggers.map { it.atMillis },
        )
    }

    @Test
    fun multipleTimesFollowWeeklyWeekdays() {
        val rule = TaskRecurrence(
            type = RecurrenceType.WEEKLY_DAYS,
            weekdaysMask = weekdaysToMask(setOf(DayOfWeek.SATURDAY)),
        )
        val reminder = millis(today, 9, 0) // Thursday
        val now = millis(today, 10, 0)
        val multiple = task(
            reminder,
            dueDate = today,
            mode = ReminderMode.MULTIPLE,
            times = "540,840",
            recurrence = rule,
        )
        val triggers = ReminderPlanner.nextTriggers(multiple, now, zone)
        val saturday = LocalDate.of(2026, 12, 26)
        assertEquals(2, triggers.size)
        assertTrue(triggers.all { it.atMillis == millis(saturday, 9, 0) || it.atMillis == millis(saturday, 14, 0) })
    }

    @Test
    fun multipleTimesAreLimitedAndParsedSafely() {
        assertEquals(listOf(540, 840), ReminderPlanner.parseTimes("840, 540, 540, 9999, -5, abc"))
        assertEquals("540,840", ReminderPlanner.formatTimes(listOf(840, 540, 540)))
        assertEquals(emptyList<Int>(), ReminderPlanner.parseTimes(""))
    }

    @Test
    fun reminderTimeRoundTripKeepsHourAndMinute() {
        val dateTime = LocalDateTime.of(today, java.time.LocalTime.of(7, 5))
        val millisValue = dateTime.atZone(zone).toInstant().toEpochMilli()
        val back = java.time.Instant.ofEpochMilli(millisValue).atZone(zone).toLocalDateTime()
        assertEquals(dateTime, back)
    }
}
