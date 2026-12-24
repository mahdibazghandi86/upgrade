package ir.vandad.upgrade.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import ir.vandad.upgrade.data.local.entity.DailyNoteEntity
import kotlinx.coroutines.flow.Flow

/** A note search result plus the names of its attachments that matched the query. */
data class NoteSearchRow(
    @Embedded val note: DailyNoteEntity,
    val matchedAttachments: String? = null,
)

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

    /**
     * Searches note text and attachment names with SQL LIKE. Both the columns and
     * the escaped query are normalized: Arabic ي/ك become Persian ی/ک and ZWNJ is
     * ignored. Newest notes come first, with at most 50 results.
     */
    @Query(
        """
        SELECT n.*,
          (
            SELECT GROUP_CONCAT(a.name, '، ')
            FROM attachments a
            WHERE a.dailyNoteId = n.id AND a.deletedAt IS NULL
              AND REPLACE(REPLACE(REPLACE(a.name, 'ي', 'ی'), 'ك', 'ک'), char(8204), '') LIKE '%' || :query || '%' ESCAPE '\'
          ) AS matchedAttachments
        FROM daily_notes n
        WHERE n.deletedAt IS NULL
          AND (
            REPLACE(REPLACE(REPLACE(n.contentMarkdown, 'ي', 'ی'), 'ك', 'ک'), char(8204), '') LIKE '%' || :query || '%' ESCAPE '\'
            OR EXISTS (
              SELECT 1 FROM attachments a
              WHERE a.dailyNoteId = n.id AND a.deletedAt IS NULL
                AND REPLACE(REPLACE(REPLACE(a.name, 'ي', 'ی'), 'ك', 'ک'), char(8204), '') LIKE '%' || :query || '%' ESCAPE '\'
            )
          )
        ORDER BY n.dateEpochDay DESC
        LIMIT 50
        """,
    )
    suspend fun searchNotes(query: String): List<NoteSearchRow>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(note: DailyNoteEntity): Long

    @Update
    suspend fun update(note: DailyNoteEntity)

    @Query("UPDATE daily_notes SET deletedAt = :now, updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long)

    @Query("DELETE FROM daily_notes WHERE id = :id")
    suspend fun hardDelete(id: Long)
}
