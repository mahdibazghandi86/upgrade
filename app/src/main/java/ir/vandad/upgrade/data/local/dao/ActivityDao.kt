package ir.vandad.upgrade.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import ir.vandad.upgrade.data.local.entity.ActivityEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityDao {
    @Query("SELECT * FROM activity_entries WHERE deletedAt IS NULL ORDER BY dateEpochDay ASC")
    fun observeAll(): Flow<List<ActivityEntryEntity>>

    @Query("SELECT * FROM activity_entries WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay AND deletedAt IS NULL ORDER BY dateEpochDay ASC")
    fun observeRange(startEpochDay: Long, endEpochDay: Long): Flow<List<ActivityEntryEntity>>

    @Query("SELECT * FROM activity_entries WHERE dateEpochDay = :epochDay")
    suspend fun findByDate(epochDay: Long): ActivityEntryEntity?

    @Query("SELECT * FROM activity_entries WHERE id = :id")
    suspend fun getById(id: Long): ActivityEntryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: ActivityEntryEntity): Long

    @Update
    suspend fun update(entry: ActivityEntryEntity)

    @Query("UPDATE activity_entries SET deletedAt = :now, updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long)

    @Query("DELETE FROM activity_entries WHERE id = :id")
    suspend fun hardDelete(id: Long)
}
