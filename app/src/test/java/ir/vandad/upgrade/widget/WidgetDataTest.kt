package ir.vandad.upgrade.widget

import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.Priority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/** Unit tests for the widget data selection, date text and scheduling. */
class WidgetDataTest {

    private val today = LocalDate.of(2026, 12, 24) // پنجشنبه ۳ دی ۱۴۰۵

    private var nextId = 1L
    private fun task(
        title: String,
        due: LocalDate? = today,
        completed: Boolean = false,
        priority: Priority = Priority.MEDIUM,
        sortOrder: Int = 0,
        deletedAt: Long? = null,
    ) = TaskEntity(
        id = nextId++,
        title = title,
        dueDateEpochDay = due?.toEpochDay(),
        priority = priority,
        isCompleted = completed,
        sortOrder = sortOrder,
        createdAt = nextId,
        updatedAt = nextId,
        deletedAt = deletedAt,
    )

    @Test
    fun selectsOnlyOpenTasksOfToday() {
        val todayTask = task("مطالعه مشتق")
        val tasks = listOf(
            todayTask,
            task("تسک فردا", due = today.plusDays(1)),
            task("تسک دیروز", due = today.minusDays(1)),
            task("تسک انجام‌شده", completed = true),
            task("تسک بی‌تاریخ", due = null),
            task("تسک حذف‌شده", deletedAt = 99L),
        )

        val result = selectTodayTasks(tasks, today)
        assertEquals(listOf(todayTask.id), result.map { it.id })
        assertEquals("مطالعه مشتق", result.single().title)
    }

    @Test
    fun limitsToFiveTasksWithMostImportantFirst() {
        val tasks = buildList {
            add(task("کم اهمیت", priority = Priority.LOW, sortOrder = 0))
            add(task("متوسط یک", priority = Priority.MEDIUM, sortOrder = 1))
            add(task("متوسط دو", priority = Priority.MEDIUM, sortOrder = 2))
            add(task("زیاد", priority = Priority.HIGH, sortOrder = 3))
            add(task("فوری", priority = Priority.URGENT, sortOrder = 4))
            add(task("متوسط سه", priority = Priority.MEDIUM, sortOrder = 5))
            add(task("کم اهمیت دو", priority = Priority.LOW, sortOrder = 6))
        }

        val result = selectTodayTasks(tasks, today)
        assertEquals(5, result.size)
        assertEquals(
            listOf("فوری", "زیاد", "متوسط یک", "متوسط دو", "متوسط سه"),
            result.map { it.title },
        )
        assertEquals(Priority.URGENT, result.first().priority)
        assertTrue(result.none { it.title == "کم اهمیت" })
    }

    @Test
    fun emptyWhenNoTaskOfToday() {
        val tasks = listOf(
            task("تسک فردا", due = today.plusDays(1)),
            task("انجام‌شده", completed = true),
        )
        assertTrue(selectTodayTasks(tasks, today).isEmpty())
    }

    @Test
    fun jalaliDateTextOfWidget() {
        assertEquals("پنجشنبه ۳ دی ۱۴۰۵", widgetDateTitle(today))
        assertEquals("جمعه ۴ دی ۱۴۰۵", widgetDateTitle(today.plusDays(1)))
    }

    @Test
    fun nextDayAlarmIsStartOfNextLocalDay() {
        val zone = ZoneId.of("Asia/Tehran")
        val now = today.atTime(10, 30).atZone(zone).toInstant().toEpochMilli()
        val expected = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        assertEquals(expected, WidgetScheduler.nextDayStartMillis(now, zone))

        // One second before midnight still points to the same next day.
        val late = today.atTime(23, 59, 59).atZone(zone).toInstant().toEpochMilli()
        assertEquals(expected, WidgetScheduler.nextDayStartMillis(late, zone))
    }
}
