package ir.vandad.upgrade.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import ir.vandad.upgrade.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE deletedAt IS NULL ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE projectId = :projectId AND deletedAt IS NULL ORDER BY sortOrder ASC, createdAt ASC")
    fun observeByProject(projectId: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE stageId = :stageId AND deletedAt IS NULL ORDER BY sortOrder ASC, createdAt ASC")
    fun observeByStage(stageId: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE dueDateEpochDay = :epochDay AND deletedAt IS NULL ORDER BY sortOrder ASC, createdAt ASC")
    fun observeByDate(epochDay: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id AND deletedAt IS NULL")
    fun observeById(id: Long): Flow<TaskEntity?>

    @Query("SELECT * FROM tasks WHERE id = :id AND deletedAt IS NULL")
    suspend fun getById(id: Long): TaskEntity?

    /**
     * Searches title, description and report with SQL LIKE. Both the columns and the
     * escaped query are normalized: Arabic ي/ك become Persian ی/ک and ZWNJ is ignored.
     * Open tasks come first, with at most 50 results.
     */
    @Query(
        """
        SELECT * FROM tasks
        WHERE deletedAt IS NULL
          AND (:openOnly = 0 OR isCompleted = 0)
          AND (
            REPLACE(REPLACE(REPLACE(title, 'ي', 'ی'), 'ك', 'ک'), char(8204), '') LIKE '%' || :query || '%' ESCAPE '\'
            OR REPLACE(REPLACE(REPLACE(description, 'ي', 'ی'), 'ك', 'ک'), char(8204), '') LIKE '%' || :query || '%' ESCAPE '\'
            OR REPLACE(REPLACE(REPLACE(IFNULL(report, ''), 'ي', 'ی'), 'ك', 'ک'), char(8204), '') LIKE '%' || :query || '%' ESCAPE '\'
          )
        ORDER BY isCompleted ASC, updatedAt DESC
        LIMIT 50
        """,
    )
    suspend fun searchTasks(query: String, openOnly: Boolean): List<TaskEntity>

    /** Open tasks of one day, used by the home screen widget. */
    @Query("SELECT * FROM tasks WHERE dueDateEpochDay = :epochDay AND isCompleted = 0 AND deletedAt IS NULL ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun openTasksForDate(epochDay: Long): List<TaskEntity>

    /** Open tasks that have a reminder, used to schedule alarms again after boot. */
    @Query("SELECT * FROM tasks WHERE deletedAt IS NULL AND isCompleted = 0 AND reminderAtMillis IS NOT NULL AND reminderMode != 'NONE'")
    suspend fun openReminderTasks(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Query("UPDATE tasks SET isCompleted = :completed, completedAtMillis = :completedAt, updatedAt = :now WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean, completedAt: Long?, now: Long)

    @Query("UPDATE tasks SET sortOrder = :sortOrder, updatedAt = :now WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int, now: Long)

    @Query("UPDATE tasks SET stageId = NULL, updatedAt = :now WHERE stageId = :stageId")
    suspend fun clearStage(stageId: Long, now: Long)

    @Query("UPDATE tasks SET deletedAt = :now, updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long)

    @Query("UPDATE tasks SET deletedAt = NULL, updatedAt = :now WHERE id = :id")
    suspend fun restore(id: Long, now: Long)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun hardDelete(id: Long)
}
