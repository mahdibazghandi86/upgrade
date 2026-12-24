package ir.vandad.upgrade.ui.tasks

import ir.vandad.upgrade.SampleData
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.util.toJalali
import ir.vandad.upgrade.util.toPersianDigits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TasksTabDataTest {
    private val today = LocalDate.of(2026, 12, 24)

    private fun task(id: Long, title: String, day: LocalDate?, done: Boolean = false) = TaskEntity(
        id = id,
        title = title,
        dueDateEpochDay = day?.toEpochDay(),
        isCompleted = done,
        createdAt = 0,
        updatedAt = 0,
    )

    private val tasks = listOf(
        task(1, "امروز انجام‌شده", today, done = true),
        task(2, "امروز باز", today),
        task(3, "فردا", today.plusDays(1)),
        task(4, "دیروز", today.minusDays(1), done = true),
        task(5, "بدون تاریخ الف", null),
        task(6, "بدون تاریخ ب", null, done = true),
    )

    @Test
    fun filters() {
        assertEquals(6, filterTasks(tasks, TaskFilter.ALL, today).size)
        assertEquals(listOf(1L, 2L), filterTasks(tasks, TaskFilter.TODAY, today).map { it.id })
        assertEquals(listOf(2L, 3L, 5L), filterTasks(tasks, TaskFilter.OPEN, today).map { it.id })
        assertEquals(listOf(1L, 4L, 6L), filterTasks(tasks, TaskFilter.DONE, today).map { it.id })
    }

    @Test
    fun groupsAreOrderedByDateAndUndatedLast() {
        val groups = groupTasksByDate(tasks, today)
        assertEquals(
            listOf(today.minusDays(1).toEpochDay(), today.toEpochDay(), today.plusDays(1).toEpochDay(), null),
            groups.map { it.epochDay },
        )
        assertEquals(listOf(1L, 2L), groups[1].tasks.map { it.id })
        assertEquals(listOf(5L, 6L), groups.last().tasks.map { it.id })
        assertEquals("بدون تاریخ", groups.last().label)
    }

    @Test
    fun todayGroupLabelHasJalaliDate() {
        val groups = groupTasksByDate(tasks, today)
        val todayLabel = groups.first { it.epochDay == today.toEpochDay() }.label
        val expectedDate = today.toJalali().formatPersian()
        assertTrue(todayLabel, todayLabel.startsWith("امروز") && todayLabel.contains(expectedDate))
    }

    @Test
    fun emptyInputGivesEmptyGroups() {
        assertTrue(groupTasksByDate(emptyList(), today).isEmpty())
    }

    @Test
    fun sampleDataGroupsWork() {
        val groups = groupTasksByDate(SampleData.tasks(), SampleData.today)
        assertTrue(groups.isNotEmpty())
        assertEquals("بدون تاریخ", groups.last().label)
    }
}
