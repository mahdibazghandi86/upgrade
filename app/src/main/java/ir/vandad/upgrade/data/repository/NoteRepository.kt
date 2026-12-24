package ir.vandad.upgrade.data.repository

import ir.vandad.upgrade.data.local.dao.DailyNoteDao
import ir.vandad.upgrade.data.local.entity.DailyNoteEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Daily markdown notes, one note per day. */
class NoteRepository(
    private val noteDao: DailyNoteDao,
    private val now: () -> Long = System::currentTimeMillis,
) {
    fun observeAll(): Flow<List<DailyNoteEntity>> = noteDao.observeAll()

    fun observeByDate(date: LocalDate): Flow<DailyNoteEntity?> =
        noteDao.observeByDate(date.toEpochDay())

    suspend fun getByDate(date: LocalDate): DailyNoteEntity? =
        noteDao.getByDate(date.toEpochDay())

    /**
     * Saves the markdown text of a day. Creates the note if it does not exist yet
     * and returns its id.
     */
    suspend fun saveNote(date: LocalDate, contentMarkdown: String): Long {
        val time = now()
        val epochDay = date.toEpochDay()
        val existing = noteDao.getByDate(epochDay)
        return if (existing == null) {
            noteDao.insert(
                DailyNoteEntity(
                    dateEpochDay = epochDay,
                    contentMarkdown = contentMarkdown,
                    createdAt = time,
                    updatedAt = time,
                ),
            )
        } else {
            noteDao.update(existing.copy(contentMarkdown = contentMarkdown, updatedAt = time))
            existing.id
        }
    }

    suspend fun softDeleteNote(noteId: Long) {
        noteDao.softDelete(noteId, now())
    }

    suspend fun hardDeleteNote(noteId: Long) {
        noteDao.hardDelete(noteId)
    }
}
