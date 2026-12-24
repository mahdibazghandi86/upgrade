package ir.vandad.upgrade.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import ir.vandad.upgrade.data.local.entity.StageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StageDao {
    @Query("SELECT * FROM stages WHERE deletedAt IS NULL ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAll(): Flow<List<StageEntity>>

    @Query("SELECT * FROM stages WHERE projectId = :projectId AND deletedAt IS NULL ORDER BY sortOrder ASC, createdAt ASC")
    fun observeByProject(projectId: Long): Flow<List<StageEntity>>

    @Query("SELECT * FROM stages WHERE id = :id AND deletedAt IS NULL")
    suspend fun getById(id: Long): StageEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(stage: StageEntity): Long

    @Update
    suspend fun update(stage: StageEntity)

    @Query("UPDATE stages SET sortOrder = :sortOrder, updatedAt = :now WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int, now: Long)

    @Query("UPDATE stages SET deletedAt = :now, updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long)

    @Query("UPDATE stages SET deletedAt = NULL, updatedAt = :now WHERE id = :id")
    suspend fun restore(id: Long, now: Long)

    @Query("DELETE FROM stages WHERE id = :id")
    suspend fun hardDelete(id: Long)
}
