package ir.vandad.upgrade.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import ir.vandad.upgrade.data.local.entity.AttachmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachments WHERE dailyNoteId = :noteId AND deletedAt IS NULL ORDER BY createdAt ASC")
    fun observeByNote(noteId: Long): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE taskId = :taskId AND deletedAt IS NULL ORDER BY createdAt ASC")
    fun observeByTask(taskId: Long): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE id = :id AND deletedAt IS NULL")
    suspend fun getById(id: Long): AttachmentEntity?

    @Query("SELECT * FROM attachments WHERE dailyNoteId = :noteId AND deletedAt IS NULL ORDER BY createdAt ASC")
    suspend fun getByNote(noteId: Long): List<AttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(attachment: AttachmentEntity): Long

    @Update
    suspend fun update(attachment: AttachmentEntity)

    @Query("UPDATE attachments SET deletedAt = :now, updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long)

    @Query("DELETE FROM attachments WHERE id = :id")
    suspend fun hardDelete(id: Long)
}
