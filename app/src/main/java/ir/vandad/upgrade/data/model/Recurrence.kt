package ir.vandad.upgrade.data.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Recurrence rule embedded in a task.
 *
 * @property weekdaysMask bit set of ISO [DayOfWeek] values (bit 0 = Monday, bit 6 = Sunday).
 *   It is used only when [type] is [RecurrenceType.WEEKLY_DAYS].
 * @property endEpochDay last day the task may repeat (Gregorian epoch day), or null for no end.
 */
data class TaskRecurrence(
    val type: RecurrenceType = RecurrenceType.NONE,
    val weekdaysMask: Int = 0,
    val endEpochDay: Long? = null,
) {
    fun weekdays(): Set<DayOfWeek> = maskToWeekdays(weekdaysMask)

    /** True when a task with this rule repeats on [date]. */
    fun occursOn(date: LocalDate): Boolean {
        if (type == RecurrenceType.NONE) return false
        if (endEpochDay != null && date.toEpochDay() > endEpochDay) return false
        return when (type) {
            RecurrenceType.NONE -> false
            RecurrenceType.DAILY -> true
            RecurrenceType.WEEKLY -> true
            RecurrenceType.MONTHLY -> true
            RecurrenceType.WEEKLY_DAYS -> (weekdaysMask and weekdayBit(date.dayOfWeek)) != 0
        }
    }

    /**
     * First date of the next occurrence after [after].
     * For WEEKLY and MONTHLY the weekday/day of month comes from [anchor].
     * Returns null when the rule is NONE, no weekday is selected, or the next date is after the end date.
     */
    fun nextDate(anchor: LocalDate, after: LocalDate): LocalDate? {
        if (type == RecurrenceType.NONE) return null
        val next = when (type) {
            RecurrenceType.NONE -> return null
            RecurrenceType.DAILY -> after.plusDays(1)
            RecurrenceType.WEEKLY -> after.with(TemporalAdjusters.next(anchor.dayOfWeek))
            RecurrenceType.MONTHLY -> {
                val candidate = after.plusMonths(1)
                val day = minOf(anchor.dayOfMonth, candidate.lengthOfMonth())
                candidate.withDayOfMonth(day)
            }
            RecurrenceType.WEEKLY_DAYS -> {
                if (weekdaysMask == 0) return null
                var candidate = after.plusDays(1)
                while ((weekdaysMask and weekdayBit(candidate.dayOfWeek)) == 0) {
                    candidate = candidate.plusDays(1)
                }
                candidate
            }
        }
        if (endEpochDay != null && next.toEpochDay() > endEpochDay) return null
        return next
    }

    /**
     * Next occurrence created when a recurring task is completed on [completedOn].
     * The search starts after the later of the task date ([anchor]) and [completedOn],
     * so a late completion never creates an occurrence in the past.
     */
    fun nextOccurrence(anchor: LocalDate, completedOn: LocalDate): LocalDate? {
        val after = if (completedOn.isAfter(anchor)) completedOn else anchor
        return nextDate(anchor, after)
    }
}

fun weekdayBit(day: DayOfWeek): Int = 1 shl (day.value - 1)

fun maskToWeekdays(mask: Int): Set<DayOfWeek> =
    DayOfWeek.entries.filter { (mask and weekdayBit(it)) != 0 }.toSet()

fun weekdaysToMask(days: Set<DayOfWeek>): Int =
    days.fold(0) { mask, day -> mask or weekdayBit(day) }
