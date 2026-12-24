package ir.vandad.upgrade.ui.calendar

import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.local.entity.StageEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.util.JalaliConverter
import ir.vandad.upgrade.util.JalaliDate
import ir.vandad.upgrade.util.toJalali
import ir.vandad.upgrade.util.toPersianDigits
import java.time.LocalDate

/** Calendar state: month grid, selected day and its tasks. */
data class CalendarUiState(
    val year: Int = 1405,
    val month: Int = 1,
    val monthTitle: String = "",
    val weeks: List<List<CalendarDay>> = emptyList(),
    val selectedDate: LocalDate = LocalDate.now(),
    val selectedTitle: String = "",
    val selectedTasks: List<TaskEntity> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val allStages: List<StageEntity> = emptyList(),
    val today: LocalDate = LocalDate.now(),
)

/** Task counts of one day, used to show a small dot under the day number. */
data class DayTaskCount(
    val total: Int = 0,
    val open: Int = 0,
) {
    val allDone: Boolean get() = total > 0 && open == 0
}

data class CalendarDay(
    val date: LocalDate,
    val jalali: JalaliDate,
    val inCurrentMonth: Boolean,
    val isToday: Boolean,
    val taskCount: DayTaskCount,
)

/** Weekday letters from Saturday to Friday. */
val PersianWeekdayLetters: List<String> = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

fun daysSinceSaturday(date: LocalDate): Int = (date.dayOfWeek.value + 1) % 7

fun previousJalaliMonth(year: Int, month: Int): Pair<Int, Int> =
    if (month == 1) year - 1 to 12 else year to month - 1

fun nextJalaliMonth(year: Int, month: Int): Pair<Int, Int> =
    if (month == 12) year + 1 to 1 else year to month + 1

/**
 * Builds the weeks of a Jalali month. Every week has 7 days from Saturday to Friday.
 * Days of the previous and next month fill the first and last weeks with
 * [CalendarDay.inCurrentMonth] = false.
 */
fun buildMonthWeeks(
    year: Int,
    month: Int,
    today: LocalDate,
    countsByEpochDay: Map<Long, DayTaskCount> = emptyMap(),
): List<List<CalendarDay>> {
    val firstDay = JalaliConverter.jalaliToGregorian(JalaliDate(year, month, 1))
    val length = JalaliConverter.monthLength(year, month)
    val leading = daysSinceSaturday(firstDay)
    val totalCells = ((leading + length + 6) / 7) * 7
    val gridStart = firstDay.minusDays(leading.toLong())

    return (0 until totalCells / 7).map { weekIndex ->
        (0 until 7).map { dayIndex ->
            val date = gridStart.plusDays((weekIndex * 7 + dayIndex).toLong())
            val jalali = date.toJalali()
            val inMonth = jalali.year == year && jalali.month == month
            CalendarDay(
                date = date,
                jalali = jalali,
                inCurrentMonth = inMonth,
                isToday = date == today,
                taskCount = if (inMonth) countsByEpochDay[date.toEpochDay()] ?: DayTaskCount() else DayTaskCount(),
            )
        }
    }
}

fun formatDayNumber(day: Int): String = toPersianDigits(day.toString())
