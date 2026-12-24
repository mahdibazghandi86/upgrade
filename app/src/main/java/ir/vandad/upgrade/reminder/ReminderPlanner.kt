package ir.vandad.upgrade.reminder

import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.RecurrenceType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Decides the next reminder time of a task. Pure logic, easy to test. */
object ReminderPlanner {

    /**
     * Reminder time to schedule now, or null when nothing should be scheduled.
     *
     * - Completed or deleted tasks have no reminder.
     * - A reminder in the future is used as is.
     * - A reminder time that has passed is skipped for a task without recurrence.
     * - For a recurring task with a passed reminder, the next occurrence date
     *   keeps the same hour and minute of the reminder.
     */
    fun nextTrigger(
        task: TaskEntity,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long? {
        if (task.isCompleted || task.deletedAt != null) return null
        val reminder = task.reminderAtMillis ?: return null
        if (reminder > nowMillis) return reminder

        val recurrence = task.recurrence
        if (recurrence.type == RecurrenceType.NONE) return null

        val reminderDateTime = Instant.ofEpochMilli(reminder).atZone(zone).toLocalDateTime()
        val time = reminderDateTime.toLocalTime()
        val anchor = task.dueDateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: reminderDateTime.toLocalDate()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        var after = if (today.isAfter(anchor)) today else anchor

        // A rule can skip many days (for example weekly on one weekday), so allow a few years.
        repeat(400) {
            val nextDate = recurrence.nextDate(anchor, after) ?: return null
            val candidate = nextDate.atTime(time).atZone(zone).toInstant().toEpochMilli()
            if (candidate > nowMillis) return candidate
            after = nextDate
        }
        return null
    }
}
