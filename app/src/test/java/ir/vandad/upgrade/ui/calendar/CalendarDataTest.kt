package ir.vandad.upgrade.ui.calendar

import ir.vandad.upgrade.util.JalaliConverter
import ir.vandad.upgrade.util.jalaliMonthTitle
import ir.vandad.upgrade.util.jalaliToLocalDate
import ir.vandad.upgrade.util.toPersianDayTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class CalendarDataTest {
    private val today = LocalDate.of(2026, 12, 24) // پنجشنبه ۳ دی ۱۴۰۵

    @Test
    fun monthLengths() {
        assertEquals(31, JalaliConverter.monthLength(1405, 1))
        assertEquals(31, JalaliConverter.monthLength(1405, 6))
        assertEquals(30, JalaliConverter.monthLength(1405, 7))
        assertEquals(30, JalaliConverter.monthLength(1405, 11))
        assertEquals(29, JalaliConverter.monthLength(1404, 12))
        assertEquals(30, JalaliConverter.monthLength(1403, 12))
    }

    @Test
    fun monthNavigationWrapsYear() {
        assertEquals(1404 to 12, previousJalaliMonth(1405, 1))
        assertEquals(1405 to 9, previousJalaliMonth(1405, 10))
        assertEquals(1406 to 1, nextJalaliMonth(1405, 12))
        assertEquals(1405 to 11, nextJalaliMonth(1405, 10))
    }

    @Test
    fun dayTitleIsPersian() {
        assertEquals("پنجشنبه ۳ دی ۱۴۰۵", today.toPersianDayTitle())
        assertEquals("دی ۱۴۰۵", jalaliMonthTitle(1405, 10))
        assertEquals("۳", formatDayNumber(3))
    }

    @Test
    fun weekStartsOnSaturdayAndMonthHasAllDays() {
        val weeks = buildMonthWeeks(1405, 10, today)

        assertTrue(weeks.size in 5..6)
        weeks.forEach { week ->
            assertEquals(7, week.size)
            assertEquals(DayOfWeek.SATURDAY, week.first().date.dayOfWeek)
            assertEquals(DayOfWeek.FRIDAY, week.last().date.dayOfWeek)
        }

        val days = weeks.flatten()
        val inMonth = days.filter { it.inCurrentMonth }
        assertEquals(30, inMonth.size)
        assertEquals(1, inMonth.first().jalali.day)
        assertEquals(30, inMonth.last().jalali.day)
        assertEquals(jalaliToLocalDate(1405, 10, 1), inMonth.first().date)
        assertEquals(1, days.count { it.isToday })
        assertTrue(days.first { it.isToday }.jalali.day == 3)
    }

    @Test
    fun adjacentMonthDaysAreMarkedAndHaveNoCounts() {
        val counts = mapOf(today.toEpochDay() to DayTaskCount(total = 2, open = 1))
        val days = buildMonthWeeks(1405, 10, today, counts).flatten()
        val otherMonth = days.first { !it.inCurrentMonth }
        assertTrue(otherMonth.taskCount.total == 0)

        val todayCell = days.first { it.isToday }
        assertEquals(DayTaskCount(total = 2, open = 1), todayCell.taskCount)
        assertFalse(todayCell.taskCount.allDone)
        assertTrue(DayTaskCount(total = 2, open = 0).allDone)
    }

    @Test
    fun firstWeekStartsInPreviousMonth() {
        // 1 Ordibehesht 1405 is not a Saturday, so the grid starts in Farvardin.
        val weeks = buildMonthWeeks(1405, 2, today)
        val first = weeks.first().first()
        assertEquals(DayOfWeek.SATURDAY, first.date.dayOfWeek)
        assertFalse(first.inCurrentMonth)
        assertEquals(1405, first.jalali.year)
        assertEquals(1, first.jalali.month)
        assertEquals(31, weeks.flatten().count { it.inCurrentMonth })
    }

    @Test
    fun weekdayLettersStartWithSaturday() {
        assertEquals(listOf("ش", "ی", "د", "س", "چ", "پ", "ج"), PersianWeekdayLetters)
    }
}
