package ir.vandad.upgrade.ui.tasks

import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.util.epochDayToLocalDate
import ir.vandad.upgrade.util.toJalali
import java.time.LocalDate

enum class TaskFilter(val label: String) {
    ALL("همه"),
    TODAY("امروز"),
    OPEN("انجام‌نشده"),
    DONE("انجام‌شده"),
}

/** One date group with a Jalali title. [epochDay] is null for tasks without a date. */
data class TaskDateGroup(
    val epochDay: Long?,
    val label: String,
    val tasks: List<TaskEntity>,
)

fun filterTasks(tasks: List<TaskEntity>, filter: TaskFilter, today: LocalDate): List<TaskEntity> {
    val todayEpochDay = today.toEpochDay()
    return when (filter) {
        TaskFilter.ALL -> tasks
        TaskFilter.TODAY -> tasks.filter { it.dueDateEpochDay == todayEpochDay }
        TaskFilter.OPEN -> tasks.filter { !it.isCompleted }
        TaskFilter.DONE -> tasks.filter { it.isCompleted }
    }
}

/**
 * Groups tasks by their Gregorian epoch day. Groups are ordered by date (oldest first),
 * and undated tasks come last in one group titled "بدون تاریخ".
 */
fun groupTasksByDate(tasks: List<TaskEntity>, today: LocalDate): List<TaskDateGroup> {
    val todayEpochDay = today.toEpochDay()
    val dated = tasks.filter { it.dueDateEpochDay != null }
        .groupBy { it.dueDateEpochDay!! }
        .toSortedMap()
        .map { (epochDay, groupTasks) ->
            val date = epochDay.epochDayToLocalDate()
            val dateText = date.toJalali().formatPersian()
            val label = if (epochDay == todayEpochDay) "امروز · $dateText" else dateText
            TaskDateGroup(epochDay = epochDay, label = label, tasks = groupTasks)
        }
    val undated = tasks.filter { it.dueDateEpochDay == null }
    return if (undated.isEmpty()) {
        dated
    } else {
        dated + TaskDateGroup(epochDay = null, label = "بدون تاریخ", tasks = undated)
    }
}
