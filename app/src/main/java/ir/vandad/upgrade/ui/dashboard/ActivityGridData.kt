package ir.vandad.upgrade.ui.dashboard

import ir.vandad.upgrade.util.monthName
import ir.vandad.upgrade.util.toJalali
import java.time.DayOfWeek
import java.time.LocalDate

/** One day cell of the activity grid. [level] is 0 (no activity) or 1..4. */
data class ActivityDay(
    val date: LocalDate,
    val count: Int,
    val level: Int,
)

/**
 * One week column. [days] has 7 entries from Saturday (index 0) to Friday (index 6).
 * A null entry is a future day and is not drawn.
 */
data class ActivityWeek(val days: List<ActivityDay?>)

/** Jalali month label placed under a week column. */
data class ActivityMonthLabel(val weekIndex: Int, val title: String)

data class ActivityGrid(
    val weeks: List<ActivityWeek>,
    val maxCount: Int,
    val labels: List<ActivityMonthLabel>,
    val firstWeekStart: LocalDate,
) {
    fun dayAt(weekIndex: Int, dayIndex: Int): ActivityDay? = weeks[weekIndex].days[dayIndex]
}

/** Level of a day: 0 for no activity, then 1..4 relative to [maxCount]. */
fun activityLevel(count: Int, maxCount: Int): Int {
    if (count <= 0 || maxCount <= 0) return 0
    val raw = (count * 4 + maxCount - 1) / maxCount
    return raw.coerceIn(1, 4)
}

/**
 * Builds a 53-week grid ending with the week of [today].
 * Week columns start on Saturday for the Persian calendar.
 */
fun buildActivityGrid(
    today: LocalDate,
    countsByEpochDay: Map<Long, Int>,
    weekCount: Int = 53,
): ActivityGrid {
    val daysSinceSaturday = (today.dayOfWeek.value + 1) % 7
    val currentWeekStart = today.minusDays(daysSinceSaturday.toLong())
    val firstWeekStart = currentWeekStart.minusWeeks((weekCount - 1).toLong())

    val rawWeeks = (0 until weekCount).map { weekIndex ->
        val weekStart = firstWeekStart.plusWeeks(weekIndex.toLong())
        (0 until 7).map { dayIndex ->
            val date = weekStart.plusDays(dayIndex.toLong())
            if (date.isAfter(today)) null else date
        }
    }
    val maxCount = rawWeeks.flatten().filterNotNull()
        .maxOfOrNull { countsByEpochDay[it.toEpochDay()] ?: 0 } ?: 0

    val weeks = rawWeeks.map { dates ->
        ActivityWeek(
            dates.map { date ->
                if (date == null) {
                    null
                } else {
                    val count = countsByEpochDay[date.toEpochDay()] ?: 0
                    ActivityDay(date = date, count = count, level = activityLevel(count, maxCount))
                }
            },
        )
    }

    val labels = mutableListOf<ActivityMonthLabel>()
    var lastMonthKey = -1
    var lastLabelWeek = -10
    for (weekIndex in 0 until weekCount) {
        val weekStart = firstWeekStart.plusWeeks(weekIndex.toLong())
        if (weekStart.dayOfWeek != DayOfWeek.SATURDAY) continue
        // Use the middle of the week so a month that starts mid-week gets its label there.
        val jalali = weekStart.plusDays(3).toJalali()
        val monthKey = jalali.year * 12 + jalali.month
        val isLastWeek = weekIndex == weekCount - 1
        if (monthKey != lastMonthKey && (weekIndex - lastLabelWeek >= 3 || isLastWeek)) {
            labels += ActivityMonthLabel(weekIndex, monthName(jalali.month))
            lastMonthKey = monthKey
            lastLabelWeek = weekIndex
        }
    }

    return ActivityGrid(
        weeks = weeks,
        maxCount = maxCount,
        labels = labels,
        firstWeekStart = firstWeekStart,
    )
}
