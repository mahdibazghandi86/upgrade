package ir.vandad.upgrade.domain

import ir.vandad.upgrade.data.model.RecurrenceType
import ir.vandad.upgrade.data.model.TaskRecurrence
import ir.vandad.upgrade.data.model.maskToWeekdays
import ir.vandad.upgrade.data.model.weekdaysToMask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class RecurrenceTest {

    @Test
    fun weeklyDaysOccursOnChosenWeekdays() {
        val rule = TaskRecurrence(
            type = RecurrenceType.WEEKLY_DAYS,
            weekdaysMask = weekdaysToMask(setOf(DayOfWeek.SATURDAY, DayOfWeek.MONDAY)),
        )
        assertTrue(rule.occursOn(LocalDate.of(2026, 12, 26))) // Saturday
        assertTrue(rule.occursOn(LocalDate.of(2026, 12, 28))) // Monday
        assertFalse(rule.occursOn(LocalDate.of(2026, 12, 27))) // Sunday
    }

    @Test
    fun nextWeeklyClassDate() {
        val rule = TaskRecurrence(
            type = RecurrenceType.WEEKLY_DAYS,
            weekdaysMask = weekdaysToMask(setOf(DayOfWeek.SATURDAY, DayOfWeek.MONDAY)),
        )
        val anchor = LocalDate.of(2026, 12, 24) // Thursday
        assertEquals(LocalDate.of(2026, 12, 26), rule.nextDate(anchor, anchor))
        assertEquals(LocalDate.of(2026, 12, 28), rule.nextDate(anchor, LocalDate.of(2026, 12, 26)))
    }

    @Test
    fun recurrenceStopsAtEndDate() {
        val end = LocalDate.of(2026, 12, 26)
        val rule = TaskRecurrence(
            type = RecurrenceType.DAILY,
            endEpochDay = end.toEpochDay(),
        )
        assertTrue(rule.occursOn(end))
        assertFalse(rule.occursOn(end.plusDays(1)))
        assertEquals(end, rule.nextDate(LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 25)))
        assertNull(rule.nextDate(LocalDate.of(2026, 12, 24), end))
        assertNull(rule.nextOccurrence(LocalDate.of(2026, 12, 24), end))
    }

    @Test
    fun weeklyAndMonthlyNextDates() {
        val weekly = TaskRecurrence(type = RecurrenceType.WEEKLY)
        assertEquals(
            LocalDate.of(2026, 12, 31),
            weekly.nextDate(LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 24)),
        )

        val monthly = TaskRecurrence(type = RecurrenceType.MONTHLY)
        assertEquals(
            LocalDate.of(2027, 2, 28),
            monthly.nextDate(LocalDate.of(2027, 1, 31), LocalDate.of(2027, 1, 31)),
        )
    }

    @Test
    fun noRecurrenceNeverOccurs() {
        val rule = TaskRecurrence()
        assertFalse(rule.occursOn(LocalDate.of(2026, 12, 24)))
        assertNull(rule.nextDate(LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 24)))
        assertNull(rule.nextOccurrence(LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 24)))
        assertTrue(maskToWeekdays(0).isEmpty())
    }

    @Test
    fun dailyNextOccurrenceIsTheDayAfterCompletion() {
        val rule = TaskRecurrence(type = RecurrenceType.DAILY)
        val anchor = LocalDate.of(2026, 12, 24)
        // Completed on its date.
        assertEquals(LocalDate.of(2026, 12, 25), rule.nextOccurrence(anchor, anchor))
        // Completed early: next is still after the task date.
        assertEquals(LocalDate.of(2026, 12, 25), rule.nextOccurrence(anchor, anchor.minusDays(2)))
        // Completed late: no occurrence in the past is created.
        assertEquals(LocalDate.of(2026, 12, 29), rule.nextOccurrence(anchor, LocalDate.of(2026, 12, 28)))
    }

    @Test
    fun weeklyMultiDaySkipsDaysNotInMask() {
        val saturday = LocalDate.of(2026, 12, 26)
        val monday = LocalDate.of(2026, 12, 28)
        val nextSaturday = LocalDate.of(2027, 1, 2)
        val rule = TaskRecurrence(
            type = RecurrenceType.WEEKLY_DAYS,
            weekdaysMask = weekdaysToMask(setOf(DayOfWeek.SATURDAY, DayOfWeek.MONDAY)),
        )
        val thursday = LocalDate.of(2026, 12, 24)
        // Thursday is not a chosen day, so the first next date is Saturday.
        assertEquals(saturday, rule.nextOccurrence(thursday, thursday))
        assertEquals(monday, rule.nextOccurrence(saturday, saturday))
        // Monday 28 December -> next chosen day is Saturday 2 January, Sunday is skipped.
        assertEquals(nextSaturday, rule.nextOccurrence(monday, monday))
        // Late completion on Sunday: Monday is the next chosen day.
        assertEquals(monday, rule.nextOccurrence(saturday, saturday.plusDays(1)))
    }

    @Test
    fun weeklyWithNoChosenDayHasNoNextOccurrence() {
        val rule = TaskRecurrence(type = RecurrenceType.WEEKLY_DAYS, weekdaysMask = 0)
        assertNull(rule.nextOccurrence(LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 24)))
    }

    @Test
    fun monthlySkipsDaysThatDoNotExistInTheMonth() {
        val rule = TaskRecurrence(type = RecurrenceType.MONTHLY)
        val jan31 = LocalDate.of(2027, 1, 31)
        assertEquals(LocalDate.of(2027, 2, 28), rule.nextOccurrence(jan31, jan31))
        // A late completion in March still lands on the last day of April.
        assertEquals(LocalDate.of(2027, 4, 30), rule.nextOccurrence(jan31, LocalDate.of(2027, 3, 1)))
    }
}
