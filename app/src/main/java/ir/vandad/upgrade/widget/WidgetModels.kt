package ir.vandad.upgrade.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import ir.vandad.upgrade.UpgradeApplication
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.Priority
import ir.vandad.upgrade.ui.theme.UpgradeColors
import ir.vandad.upgrade.util.toPersianDayTitle
import java.time.LocalDate

/** One task row inside the home screen widget. */
data class WidgetTask(
    val id: Long,
    val title: String,
    val priority: Priority,
)

/** Everything the widget shows for one day. */
data class WidgetSnapshot(
    val dateTitle: String,
    val tasks: List<WidgetTask>,
)

/** Maximum number of tasks shown in the widget. */
const val WIDGET_TASK_LIMIT = 5

/** Jalali date text of the widget, for example "پنجشنبه ۳ دی ۱۴۰۵". */
fun widgetDateTitle(today: LocalDate): String = today.toPersianDayTitle()

/**
 * Picks the open tasks of [today] for the widget: no completed tasks, no tasks
 * of other days and no tasks without a date. The most important tasks come
 * first and at most [limit] tasks are returned.
 */
fun selectTodayTasks(
    tasks: List<TaskEntity>,
    today: LocalDate,
    limit: Int = WIDGET_TASK_LIMIT,
): List<WidgetTask> {
    val todayEpochDay = today.toEpochDay()
    return tasks.asSequence()
        .filter { !it.isCompleted && it.deletedAt == null && it.dueDateEpochDay == todayEpochDay }
        .sortedWith(
            compareBy<TaskEntity>(
                { -it.priority.ordinal },
                { it.sortOrder },
                { it.createdAt },
            ),
        )
        .take(limit)
        .map { WidgetTask(id = it.id, title = it.title, priority = it.priority) }
        .toList()
}

/** Loads the widget snapshot from the database. */
suspend fun loadWidgetSnapshot(context: Context, today: LocalDate = LocalDate.now()): WidgetSnapshot {
    val app = context.applicationContext as? UpgradeApplication
        ?: return WidgetSnapshot(dateTitle = widgetDateTitle(today), tasks = emptyList())
    val tasks = app.database.taskDao().openTasksForDate(today.toEpochDay())
    return WidgetSnapshot(
        dateTitle = widgetDateTitle(today),
        tasks = selectTodayTasks(tasks, today),
    )
}

/** Dot color of each priority in the widget, the same as the app palette. */
fun widgetPriorityColor(priority: Priority): Color = when (priority) {
    Priority.LOW -> UpgradeColors.TextMuted
    Priority.MEDIUM -> UpgradeColors.Blue
    Priority.HIGH -> Color(0xFFF0883E)
    Priority.URGENT -> UpgradeColors.Red
}
