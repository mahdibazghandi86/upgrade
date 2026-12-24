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
        assertTrue(maskToWeekdays(0).isEmpty())
    }
}
