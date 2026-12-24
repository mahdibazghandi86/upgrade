package ir.vandad.upgrade.reminder

import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.RecurrenceType
import ir.vandad.upgrade.data.model.ReminderMode
import ir.vandad.upgrade.data.model.weekdayBit
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One scheduled alarm of a task: [slot] is the index of its time of day. */
data class ReminderTrigger(val slot: Int, val atMillis: Long)

/** Decides the next reminder times of a task. Pure logic, easy to test. */
object ReminderPlanner {

    /** Maximum number of reminder times per task. */
    const val MAX_TIMES = 12

    /** Parses the comma separated minutes-of-day column into a sorted list. */
    fun parseTimes(csv: String): List<Int> = csv.split(',')
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 0 until MINUTES_PER_DAY }
        .distinct()
        .sorted()
        .take(MAX_TIMES)

    /** Formats minutes of day for the database column. */
    fun formatTimes(minutes: List<Int>): String = minutes
        .filter { it in 0 until MINUTES_PER_DAY }
        .distinct()
        .sorted()
        .take(MAX_TIMES)
        .joinToString(",")

    /** Time of day (minute of day) stored in [TaskEntity.reminderAtMillis]. */
    fun reminderMinuteOfDay(task: TaskEntity, zone: ZoneId = ZoneId.systemDefault()): Int? {
        val millis = task.reminderAtMillis ?: return null
        val time = Instant.ofEpochMilli(millis).atZone(zone).toLocalTime()
        return time.hour * 60 + time.minute
    }

    /**
     * Times of day of the task, one per alarm slot.
     * ONCE and DAILY use the time in [TaskEntity.reminderAtMillis].
     * MULTIPLE uses [TaskEntity.reminderTimes], falling back to the anchor time.
     */
    fun reminderTimes(task: TaskEntity, zone: ZoneId = ZoneId.systemDefault()): List<Int> {
        if (task.reminderMode == ReminderMode.NONE) return emptyList()
        val anchorTime = reminderMinuteOfDay(task, zone) ?: return emptyList()
        return when (task.reminderMode) {
            ReminderMode.NONE -> emptyList()
            ReminderMode.ONCE, ReminderMode.DAILY -> listOf(anchorTime)
            ReminderMode.MULTIPLE -> parseTimes(task.reminderTimes).ifEmpty { listOf(anchorTime) }
        }
    }

    /**
     * Next alarm time of a single slot, or null when nothing should be scheduled.
     *
     * - Completed or deleted tasks have no reminder.
     * - ONCE fires only at [TaskEntity.reminderAtMillis].
     * - DAILY and MULTIPLE fire on the next allowed day at that time of day.
     * - When the task repeats weekly, only its weekdays are allowed.
     */
    fun nextTrigger(
        task: TaskEntity,
        slot: Int,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long? {
        if (task.isCompleted || task.deletedAt != null) return null
        val anchorMillis = task.reminderAtMillis ?: return null
        if (task.reminderMode == ReminderMode.NONE) return null

        val anchorDateTime = Instant.ofEpochMilli(anchorMillis).atZone(zone).toLocalDateTime()
        val anchorDate = task.dueDateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: anchorDateTime.toLocalDate()

        if (task.reminderMode == ReminderMode.ONCE) {
            return if (slot == 0 && anchorMillis > nowMillis) anchorMillis else null
        }

        val minuteOfDay = reminderTimes(task, zone).getOrNull(slot) ?: return null
        val nowDate = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        var date = if (anchorDate.isAfter(nowDate)) anchorDate else nowDate
        val hour = minuteOfDay / 60
        val minute = minuteOfDay % 60

        // A weekly rule can skip many days, so allow a few years.
        repeat(400) {
            if (isAllowedDay(task, anchorDate, date)) {
                val candidate = date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
                if (candidate > nowMillis) return candidate
            }
            date = date.plusDays(1)
        }
        return null
    }

    /** All next triggers of the task, one per time slot, sorted by slot. */
    fun nextTriggers(
        task: TaskEntity,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<ReminderTrigger> {
        if (task.isCompleted || task.deletedAt != null) return emptyList()
        if (task.reminderAtMillis == null || task.reminderMode == ReminderMode.NONE) return emptyList()
        val slots = if (task.reminderMode == ReminderMode.ONCE) 1 else reminderTimes(task, zone).size
        return (0 until slots).mapNotNull { slot ->
            nextTrigger(task, slot, nowMillis, zone)?.let { ReminderTrigger(slot = slot, atMillis = it) }
        }
    }

    /** Earliest next trigger of the task, kept for callers that need one time. */
    fun nextTrigger(
        task: TaskEntity,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long? = nextTriggers(task, nowMillis, zone).minByOrNull { it.atMillis }?.atMillis

    /** True when the reminder may fire on [date] under the task recurrence rule. */
    fun isAllowedDay(task: TaskEntity, anchor: LocalDate, date: LocalDate): Boolean {
        val recurrence = task.recurrence
        if (recurrence.endEpochDay != null && date.toEpochDay() > recurrence.endEpochDay) return false
        return when (recurrence.type) {
            RecurrenceType.NONE, RecurrenceType.DAILY, RecurrenceType.MONTHLY -> true
            RecurrenceType.WEEKLY -> date.dayOfWeek == anchor.dayOfWeek
            RecurrenceType.WEEKLY_DAYS -> (recurrence.weekdaysMask and weekdayBit(date.dayOfWeek)) != 0
        }
    }

    private const val MINUTES_PER_DAY = 24 * 60
}
