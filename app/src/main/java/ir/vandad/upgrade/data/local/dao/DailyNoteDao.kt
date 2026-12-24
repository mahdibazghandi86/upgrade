package ir.vandad.upgrade.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import ir.vandad.upgrade.data.local.entity.DailyNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyNoteDao {
    @Query("SELECT * FROM daily_notes WHERE deletedAt IS NULL ORDER BY dateEpochDay DESC")
    fun observeAll(): Flow<List<DailyNoteEntity>>

    @Query("SELECT * FROM daily_notes WHERE dateEpochDay = :epochDay AND deletedAt IS NULL")
    fun observeByDate(epochDay: Long): Flow<DailyNoteEntity?>

    @Query("SELECT * FROM daily_notes WHERE dateEpochDay = :epochDay AND deletedAt IS NULL")
    suspend fun getByDate(epochDay: Long): DailyNoteEntity?

    @Query("SELECT * FROM daily_notes WHERE id = :id AND deletedAt IS NULL")
    suspend fun getById(id: Long): DailyNoteEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(note: DailyNoteEntity): Long

    @Update
    suspend fun update(note: DailyNoteEntity)

    @Query("UPDATE daily_notes SET deletedAt = :now, updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long)

    @Query("DELETE FROM daily_notes WHERE id = :id")
    suspend fun hardDelete(id: Long)
}
