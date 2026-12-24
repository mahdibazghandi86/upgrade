package ir.vandad.upgrade.data.repository

import androidx.room.withTransaction
import ir.vandad.upgrade.data.local.UpgradeDatabase
import ir.vandad.upgrade.data.local.dao.ActivityDao
import ir.vandad.upgrade.data.local.dao.TaskDao
import ir.vandad.upgrade.data.local.entity.ActivityEntryEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.Priority
import ir.vandad.upgrade.data.model.ReminderMode
import ir.vandad.upgrade.data.model.TaskRecurrence
import ir.vandad.upgrade.reminder.ReminderScheduler
import ir.vandad.upgrade.util.millisToLocalDate
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Tasks and completion. Completing or re-opening a task also updates the
 * activity entry of the current day. Completing a recurring task creates
 * the next occurrence, and the report text is stored on the task.
 */
class TaskRepository(
    private val database: UpgradeDatabase,
    private val taskDao: TaskDao,
    private val activityDao: ActivityDao,
    private val reminderScheduler: ReminderScheduler? = null,
    /** Called after every change that can affect the home screen widget. */
    private val onTasksChanged: suspend () -> Unit = {},
    private val now: () -> Long = System::currentTimeMillis,
    private val today: () -> LocalDate = { LocalDate.now() },
) {
    fun observeAll(): Flow<List<TaskEntity>> = taskDao.observeAll()

    fun observeByProject(projectId: Long): Flow<List<TaskEntity>> =
        taskDao.observeByProject(projectId)

    fun observeByStage(stageId: Long): Flow<List<TaskEntity>> =
        taskDao.observeByStage(stageId)

    fun observeByDate(date: LocalDate): Flow<List<TaskEntity>> =
        taskDao.observeByDate(date.toEpochDay())

    fun observeTask(id: Long): Flow<TaskEntity?> = taskDao.observeById(id)

    suspend fun getTask(id: Long): TaskEntity? = taskDao.getById(id)

    suspend fun addTask(
        title: String,
        description: String = "",
        dueDate: LocalDate? = null,
        reminderAtMillis: Long? = null,
        reminderMode: ReminderMode = if (reminderAtMillis != null) ReminderMode.ONCE else ReminderMode.NONE,
        reminderTimes: String = "",
        priority: Priority = Priority.MEDIUM,
        projectId: Long? = null,
        stageId: Long? = null,
        report: String? = null,
        reportRequired: Boolean = false,
        sortOrder: Int = 0,
        recurrence: TaskRecurrence = TaskRecurrence(),
    ): Long {
        val time = now()
        val entity = TaskEntity(
            title = title,
            description = description,
            dueDateEpochDay = dueDate?.toEpochDay(),
            reminderAtMillis = reminderAtMillis,
            reminderMode = reminderMode,
            reminderTimes = reminderTimes,
            priority = priority,
            projectId = projectId,
            stageId = stageId,
            report = report,
            reportRequired = reportRequired,
            sortOrder = sortOrder,
            recurrence = recurrence,
            createdAt = time,
            updatedAt = time,
        )
        val id = taskDao.insert(entity)
        reminderScheduler?.schedule(entity.copy(id = id))
        onTasksChanged()
        return id
    }

    suspend fun updateTask(task: TaskEntity) {
        val updated = task.copy(updatedAt = now())
        taskDao.update(updated)
        if (updated.isCompleted || updated.deletedAt != null) {
            reminderScheduler?.cancel(updated.id)
        } else {
            reminderScheduler?.schedule(updated)
        }
        onTasksChanged()
    }

    /** Open tasks with a reminder, for scheduling after a reboot or an app update. */
    suspend fun getReminderTasks(): List<TaskEntity> = taskDao.openReminderTasks()

    suspend fun updateSortOrder(taskId: Long, sortOrder: Int) {
        taskDao.updateSortOrder(taskId, sortOrder, now())
        onTasksChanged()
    }

    /**
     * Marks a task done or not done, and updates today's activity count.
     * When [report] is given for a completed task, it is saved in the task.
     * A completed recurring task gets a new open task for its next date.
     */
    suspend fun setCompleted(taskId: Long, completed: Boolean, report: String? = null) {
        val time = now()
        database.withTransaction {
            val task = taskDao.getById(taskId) ?: return@withTransaction
            if (task.isCompleted == completed) return@withTransaction

            if (completed) {
                val reportText = report?.trim()?.takeIf { it.isNotEmpty() }
                taskDao.update(
                    task.copy(
                        isCompleted = true,
                        completedAtMillis = time,
                        report = reportText ?: task.report,
                        updatedAt = time,
                    ),
                )
                reminderScheduler?.cancel(task.id)
                adjustActivity(today().toEpochDay(), +1, time)

                val anchorEpochDay = task.dueDateEpochDay
                if (anchorEpochDay != null && task.recurrence.type != ir.vandad.upgrade.data.model.RecurrenceType.NONE) {
                    val anchor = LocalDate.ofEpochDay(anchorEpochDay)
                    val nextDate = task.recurrence.nextOccurrence(anchor, today())
                    if (nextDate != null) {
                        val shiftMillis = (nextDate.toEpochDay() - anchorEpochDay) * MILLIS_PER_DAY
                        val nextTask = task.copy(
                            id = 0,
                            dueDateEpochDay = nextDate.toEpochDay(),
                            reminderAtMillis = task.reminderAtMillis?.plus(shiftMillis),
                            isCompleted = false,
                            completedAtMillis = null,
                            report = null,
                            createdAt = time,
                            updatedAt = time,
                        )
                        val nextId = taskDao.insert(nextTask)
                        reminderScheduler?.schedule(nextTask.copy(id = nextId))
                    }
                }
            } else {
                taskDao.setCompleted(
                    id = taskId,
                    completed = false,
                    completedAt = null,
                    now = time,
                )
                val completedDay = task.completedAtMillis?.let { it.millisToLocalDate().toEpochDay() }
                if (completedDay != null) adjustActivity(completedDay, -1, time)
                // Opening the task again turns its reminder back on.
                taskDao.getById(taskId)?.let { reopened -> reminderScheduler?.schedule(reopened) }
            }
        }
        onTasksChanged()
    }

    private suspend fun adjustActivity(epochDay: Long, delta: Int, time: Long) {
        val existing = activityDao.findByDate(epochDay)
        if (existing == null) {
            activityDao.insert(
                ActivityEntryEntity(
                    dateEpochDay = epochDay,
                    completedCount = maxOf(delta, 0),
                    createdAt = time,
                    updatedAt = time,
                ),
            )
        } else {
            activityDao.update(
                existing.copy(
                    completedCount = maxOf(existing.completedCount + delta, 0),
                    updatedAt = time,
                    deletedAt = null,
                ),
            )
        }
    }

    /** Moves all tasks of a stage to "no stage" (used when a stage is deleted). */
    suspend fun clearStage(stageId: Long) {
        taskDao.clearStage(stageId, now())
    }

    suspend fun softDeleteTask(taskId: Long) {
        taskDao.softDelete(taskId, now())
        reminderScheduler?.cancel(taskId)
        onTasksChanged()
    }

    suspend fun restoreTask(taskId: Long) {
        taskDao.restore(taskId, now())
        val task = taskDao.getById(taskId)
        if (task != null) reminderScheduler?.schedule(task)
        onTasksChanged()
    }

    suspend fun hardDeleteTask(taskId: Long) {
        reminderScheduler?.cancel(taskId)
        taskDao.hardDelete(taskId)
        onTasksChanged()
    }

    private companion object {
        const val MILLIS_PER_DAY = 86_400_000L
    }
}
