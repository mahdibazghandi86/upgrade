package ir.vandad.upgrade.data

import androidx.room.Room
import ir.vandad.upgrade.data.local.UpgradeDatabase
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.Priority
import ir.vandad.upgrade.data.model.RecurrenceType
import ir.vandad.upgrade.data.model.TaskRecurrence
import ir.vandad.upgrade.data.model.weekdaysToMask
import ir.vandad.upgrade.data.repository.ProjectRepository
import ir.vandad.upgrade.data.repository.TaskRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.DayOfWeek
import java.time.LocalDate

/** Room tests for saving the task fields and for recurrence on completion. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TaskRepositoryTest {

    private val now = 1_766_500_000_000L
    private val today = LocalDate.of(2026, 12, 24) // Thursday
    private lateinit var database: UpgradeDatabase
    private lateinit var tasks: TaskRepository
    private lateinit var projects: ProjectRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), UpgradeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        tasks = TaskRepository(
            database = database,
            taskDao = database.taskDao(),
            activityDao = database.activityDao(),
            now = { now },
            today = { today },
        )
        projects = ProjectRepository(
            projectDao = database.projectDao(),
            stageDao = database.stageDao(),
            taskDao = database.taskDao(),
            now = { now },
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun newFieldsAreStoredAndReadBack() = runBlocking {
        val projectId = projects.addProject("ریاضی")
        val stageId = projects.addStage(projectId, "فصل اول")
        val rule = TaskRecurrence(
            type = RecurrenceType.WEEKLY_DAYS,
            weekdaysMask = weekdaysToMask(setOf(DayOfWeek.SATURDAY, DayOfWeek.MONDAY)),
            endEpochDay = LocalDate.of(2027, 3, 20).toEpochDay(),
        )
        val id = tasks.addTask(
            title = "کلاس هفتگی",
            description = "توضیح کوتاه",
            dueDate = today,
            reminderAtMillis = now + 3_600_000L,
            priority = Priority.URGENT,
            projectId = projectId,
            stageId = stageId,
            report = "گزارش قبلی",
            reportRequired = true,
            recurrence = rule,
        )

        val saved = tasks.getTask(id)!!
        assertEquals("کلاس هفتگی", saved.title)
        assertEquals("توضیح کوتاه", saved.description)
        assertEquals(today.toEpochDay(), saved.dueDateEpochDay)
        assertEquals(now + 3_600_000L, saved.reminderAtMillis)
        assertEquals(Priority.URGENT, saved.priority)
        assertEquals(projectId, saved.projectId)
        assertEquals(stageId, saved.stageId)
        assertEquals("گزارش قبلی", saved.report)
        assertTrue(saved.reportRequired)
        assertEquals(rule, saved.recurrence)
    }

    @Test
    fun editingTaskUpdatesFieldsAndKeepsCompletionState() = runBlocking {
        val id = tasks.addTask(title = "قبلی", priority = Priority.LOW, reportRequired = false)
        val saved = tasks.getTask(id)!!
        tasks.updateTask(
            saved.copy(
                title = "بعدی",
                priority = Priority.HIGH,
                reportRequired = true,
                description = "شرح",
            ),
        )
        val updated = tasks.getTask(id)!!
        assertEquals("بعدی", updated.title)
        assertEquals(Priority.HIGH, updated.priority)
        assertTrue(updated.reportRequired)
        assertFalse(updated.isCompleted)
    }

    @Test
    fun completingRecurringDailyTaskCreatesNextOccurrence() = runBlocking {
        val projectId = projects.addProject("ریاضی")
        val stageId = projects.addStage(projectId, "فصل اول")
        val id = tasks.addTask(
            title = "مرور روزانه",
            description = "ده دقیقه",
            dueDate = today,
            reminderAtMillis = now + 1_000L,
            priority = Priority.MEDIUM,
            projectId = projectId,
            stageId = stageId,
            reportRequired = true,
            recurrence = TaskRecurrence(type = RecurrenceType.DAILY),
        )

        tasks.setCompleted(id, true, "  عالی بود  ")

        val done = tasks.getTask(id)!!
        assertTrue(done.isCompleted)
        assertEquals("عالی بود", done.report)

        val all = database.taskDao().observeAll().first()
        assertEquals(2, all.size)
        val next = all.first { it.id != id }
        assertNotEquals(id, next.id)
        assertEquals("مرور روزانه", next.title)
        assertEquals("ده دقیقه", next.description)
        assertEquals(today.plusDays(1).toEpochDay(), next.dueDateEpochDay)
        assertEquals(now + 1_000L + 86_400_000L, next.reminderAtMillis)
        assertEquals(Priority.MEDIUM, next.priority)
        assertEquals(projectId, next.projectId)
        assertEquals(stageId, next.stageId)
        assertFalse(next.isCompleted)
        assertNull(next.report)
        assertTrue(next.reportRequired)
        assertEquals(RecurrenceType.DAILY, next.recurrence.type)

        // Progress: one done (old task) and one open (new task).
        val progress = projects.observeProgress(projectId).first()
        assertEquals(2, progress.totalTasks)
        assertEquals(1, progress.completedTasks)
        val stageProgress = progress.stages.first { it.stageId == stageId }
        assertEquals(2, stageProgress.totalTasks)
        assertEquals(1, stageProgress.completedTasks)

        val activity = database.activityDao().findByDate(today.toEpochDay())
        assertEquals(1, activity?.completedCount)
    }

    @Test
    fun completingWeeklyMultiDayTaskUsesNextChosenDay() = runBlocking {
        val id = tasks.addTask(
            title = "کلاس زبان",
            dueDate = today, // Thursday
            recurrence = TaskRecurrence(
                type = RecurrenceType.WEEKLY_DAYS,
                weekdaysMask = weekdaysToMask(setOf(DayOfWeek.SATURDAY, DayOfWeek.MONDAY)),
            ),
        )
        tasks.setCompleted(id, true)
        val next = database.taskDao().observeAll().first().first { it.id != id }
        assertEquals(LocalDate.of(2026, 12, 26).toEpochDay(), next.dueDateEpochDay) // Saturday
        assertNull(next.report)
        assertFalse(next.isCompleted)
    }

    @Test
    fun nonRecurringTaskDoesNotCreateNextOccurrence() = runBlocking {
        val id = tasks.addTask(title = "یک‌بار مصرف", dueDate = today)
        tasks.setCompleted(id, true, "انجام شد")
        val all = database.taskDao().observeAll().first()
        assertEquals(1, all.size)
        assertEquals("انجام شد", tasks.getTask(id)!!.report)
    }

    @Test
    fun taskWithoutReportSwitchStoresNoReport() = runBlocking {
        val id = tasks.addTask(title = "بدون گزارش", dueDate = today, reportRequired = false)
        tasks.setCompleted(id, true, null)
        val done = tasks.getTask(id)!!
        assertTrue(done.isCompleted)
        assertNull(done.report)
    }
}
