package ir.vandad.upgrade.data.repository

import androidx.room.withTransaction
import ir.vandad.upgrade.data.local.UpgradeDatabase
import ir.vandad.upgrade.data.local.dao.ActivityDao
import ir.vandad.upgrade.data.local.dao.TaskDao
import ir.vandad.upgrade.data.local.entity.ActivityEntryEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.Priority
import ir.vandad.upgrade.data.model.TaskRecurrence
import ir.vandad.upgrade.util.millisToLocalDate
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Tasks and completion. Completing or re-opening a task also updates the
 * activity entry of the current day.
 */
class TaskRepository(
    private val database: UpgradeDatabase,
    private val taskDao: TaskDao,
    private val activityDao: ActivityDao,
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
        priority: Priority = Priority.MEDIUM,
        projectId: Long? = null,
        stageId: Long? = null,
        report: String? = null,
        sortOrder: Int = 0,
        recurrence: TaskRecurrence = TaskRecurrence(),
    ): Long {
        val time = now()
        return taskDao.insert(
            TaskEntity(
                title = title,
                description = description,
                dueDateEpochDay = dueDate?.toEpochDay(),
                reminderAtMillis = reminderAtMillis,
                priority = priority,
                projectId = projectId,
                stageId = stageId,
                report = report,
                sortOrder = sortOrder,
                recurrence = recurrence,
                createdAt = time,
                updatedAt = time,
            ),
        )
    }

    suspend fun updateTask(task: TaskEntity) {
        taskDao.update(task.copy(updatedAt = now()))
    }

    suspend fun updateSortOrder(taskId: Long, sortOrder: Int) {
        taskDao.updateSortOrder(taskId, sortOrder, now())
    }

    /** Marks a task done or not done, and updates today's activity count. */
    suspend fun setCompleted(taskId: Long, completed: Boolean) {
        val time = now()
        database.withTransaction {
            val task = taskDao.getById(taskId) ?: return@withTransaction
            if (task.isCompleted == completed) return@withTransaction

            taskDao.setCompleted(
                id = taskId,
                completed = completed,
                completedAt = if (completed) time else null,
                now = time,
            )
            if (completed) {
                adjustActivity(today().toEpochDay(), +1, time)
            } else {
                val completedDay = task.completedAtMillis?.let { it.millisToLocalDate().toEpochDay() }
                if (completedDay != null) adjustActivity(completedDay, -1, time)
            }
        }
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
    }

    suspend fun restoreTask(taskId: Long) {
        taskDao.restore(taskId, now())
    }

    suspend fun hardDeleteTask(taskId: Long) {
        taskDao.hardDelete(taskId)
    }
}
