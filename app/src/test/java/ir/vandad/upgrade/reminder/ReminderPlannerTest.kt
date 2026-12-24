package ir.vandad.upgrade.reminder

import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.RecurrenceType
import ir.vandad.upgrade.data.model.TaskRecurrence
import ir.vandad.upgrade.data.model.weekdaysToMask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    ) = TaskEntity(
        id = 1,
        title = "تسک",
        dueDateEpochDay = dueDate?.toEpochDay(),
        reminderAtMillis = reminderAt,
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
        assertNull(ReminderPlanner.nextTrigger(task(null), now, zone))
    }

    @Test
    fun passedReminderOfDailyTaskMovesToTomorrowSameTime() {
        val reminder = millis(today, 8, 0)
        val now = millis(today, 10, 0)
        val next = ReminderPlanner.nextTrigger(
            task(reminder, recurrence = TaskRecurrence(type = RecurrenceType.DAILY)),
            now,
            zone,
        )
        assertEquals(millis(today.plusDays(1), 8, 0), next)
    }

    @Test
    fun passedReminderOfWeeklyTaskMovesToNextChosenDaySameTime() {
        val reminder = millis(today, 8, 0) // Thursday
        val now = millis(today, 10, 0)
        val rule = TaskRecurrence(
            type = RecurrenceType.WEEKLY_DAYS,
            weekdaysMask = weekdaysToMask(setOf(DayOfWeek.SATURDAY, DayOfWeek.MONDAY)),
        )
        val next = ReminderPlanner.nextTrigger(task(reminder, recurrence = rule), now, zone)
        // Next chosen day after Thursday is Saturday 26 December, same hour.
        assertEquals(millis(LocalDate.of(2026, 12, 26), 8, 0), next)
    }

    @Test
    fun recurringTaskAfterEndDateHasNoReminder() {
        val reminder = millis(today, 8, 0)
        val now = millis(today, 10, 0)
        val rule = TaskRecurrence(
            type = RecurrenceType.DAILY,
            endEpochDay = today.toEpochDay(),
        )
        assertNull(ReminderPlanner.nextTrigger(task(reminder, recurrence = rule), now, zone))
    }

    @Test
    fun reminderTimeRoundTripKeepsHourAndMinute() {
        val dateTime = LocalDateTime.of(today, java.time.LocalTime.of(7, 5))
        val millisValue = dateTime.atZone(zone).toInstant().toEpochMilli()
        val back = java.time.Instant.ofEpochMilli(millisValue).atZone(zone).toLocalDateTime()
        assertEquals(dateTime, back)
    }
}
