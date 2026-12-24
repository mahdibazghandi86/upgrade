package ir.vandad.upgrade.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class JalaliDateTest {

    @Test
    fun knownGregorianToJalaliDates() {
        assertEquals(JalaliDate(1405, 10, 3), LocalDate.of(2026, 12, 24).toJalali())
        assertEquals(JalaliDate(1405, 1, 1), LocalDate.of(2026, 3, 21).toJalali())
        assertEquals(JalaliDate(1403, 12, 30), LocalDate.of(2025, 3, 20).toJalali())
        assertEquals(JalaliDate(1402, 12, 29), LocalDate.of(2024, 3, 19).toJalali())
        assertEquals(JalaliDate(1404, 1, 1), LocalDate.of(2025, 3, 21).toJalali())
    }

    @Test
    fun knownJalaliToGregorianDates() {
        assertEquals(LocalDate.of(2026, 12, 24), jalaliToLocalDate(1405, 10, 3))
        assertEquals(LocalDate.of(2026, 3, 21), jalaliToLocalDate(1405, 1, 1))
        assertEquals(LocalDate.of(2025, 3, 20), jalaliToLocalDate(1403, 12, 30))
        assertEquals(LocalDate.of(2024, 3, 19), jalaliToLocalDate(1402, 12, 29))
    }

    @Test
    fun roundTripForTenYears() {
        var date = LocalDate.of(2020, 1, 1)
        val end = LocalDate.of(2030, 12, 31)
        while (!date.isAfter(end)) {
            val jalali = date.toJalali()
            assertEquals("Round trip failed for $date ($jalali)", date, jalali.toLocalDate())
            assertTrue(jalali.month in 1..12)
            val maxDay = if (jalali.month <= 6) 31 else if (jalali.month <= 11) 30 else 30
            assertTrue(jalali.day in 1..maxDay)
            date = date.plusDays(1)
        }
    }

    @Test
    fun leapYears() {
        assertTrue(JalaliConverter.isLeapYear(1403))
        assertFalse(JalaliConverter.isLeapYear(1404))
        assertTrue(JalaliConverter.isLeapYear(1399))
    }

    @Test
    fun formatting() {
        val jalali = LocalDate.of(2026, 12, 24).toJalali()
        assertEquals("1405/10/03", jalali.format())
        assertEquals("1405/10/03", LocalDate.of(2026, 12, 24).toJalaliString())
        assertEquals("۳ دی ۱۴۰۵", jalali.formatPersian())
        assertEquals("۱۴۰۵/۱۰/۰۳", toPersianDigits(jalali.format()))
        assertEquals("3", toLatinDigits("۳"))
    }

    @Test
    fun monthNames() {
        assertEquals("فروردین", monthName(1))
        assertEquals("دی", monthName(10))
        assertEquals("اسفند", monthName(12))
    }

    @Test
    fun epochDayHelpers() {
        val date = LocalDate.of(2026, 12, 24)
        assertEquals(date.toEpochDay(), date.toEpochDayLong())
        assertEquals(date, date.toEpochDayLong().epochDayToLocalDate())
        assertEquals(JalaliDate(1405, 10, 3), date.toEpochDayLong().epochDayToJalali())
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidJalaliMonthThrows() {
        JalaliConverter.jalaliToGregorian(JalaliDate(1405, 13, 1))
    }

    @Test
    fun parseJalaliDateText() {
        val expected = LocalDate.of(2026, 12, 24)
        assertEquals(expected, parseJalaliDate("1405/10/03"))
        assertEquals(expected, parseJalaliDate("۱۴۰۵/۱۰/۰۳"))
        assertEquals(expected, parseJalaliDate("1405-10-3"))
        assertEquals(null, parseJalaliDate(""))
        assertEquals(null, parseJalaliDate("1405/13/01"))
        assertEquals(null, parseJalaliDate("1405/12/30"))
        assertEquals(null, parseJalaliDate("hello"))
    }
}
