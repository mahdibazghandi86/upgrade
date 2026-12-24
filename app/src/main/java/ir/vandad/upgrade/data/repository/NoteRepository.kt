package ir.vandad.upgrade.data.repository

import ir.vandad.upgrade.data.local.dao.AttachmentDao
import ir.vandad.upgrade.data.local.dao.DailyNoteDao
import ir.vandad.upgrade.data.local.entity.DailyNoteEntity
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.time.LocalDate

/**
 * Daily markdown notes, one note per day.
 * Saving empty text removes the note, except when the note still has attachments.
 */
class NoteRepository(
    private val noteDao: DailyNoteDao,
    private val attachmentDao: AttachmentDao? = null,
    private val filesDir: File? = null,
    private val now: () -> Long = System::currentTimeMillis,
) {
    fun observeAll(): Flow<List<DailyNoteEntity>> = noteDao.observeAll()

    fun observeByDate(date: LocalDate): Flow<DailyNoteEntity?> =
        noteDao.observeByDate(date.toEpochDay())

    suspend fun getByDate(date: LocalDate): DailyNoteEntity? =
        noteDao.getByDate(date.toEpochDay())

    /**
     * Saves the markdown text of a day. Creates the note if it does not exist yet.
     * Empty text deletes the note (and its attachments) when the note has no attachments.
     * Returns the note id, or null when the note was deleted.
     */
    suspend fun saveNote(date: LocalDate, contentMarkdown: String): Long? {
        val time = now()
        val epochDay = date.toEpochDay()
        val existing = noteDao.getByDate(epochDay)

        if (contentMarkdown.isBlank()) {
            if (existing == null) return null
            val attachments = attachmentDao?.getByNote(existing.id).orEmpty()
            if (attachments.isEmpty()) {
                noteDao.softDelete(existing.id, time)
                return null
            }
            if (existing.contentMarkdown.isNotEmpty()) {
                noteDao.update(existing.copy(contentMarkdown = "", updatedAt = time))
            }
            return existing.id
        }

        if (existing == null) {
            return noteDao.insert(
                DailyNoteEntity(
                    dateEpochDay = epochDay,
                    contentMarkdown = contentMarkdown,
                    createdAt = time,
                    updatedAt = time,
                ),
            )
        }
        if (existing.contentMarkdown == contentMarkdown) return existing.id
        noteDao.update(existing.copy(contentMarkdown = contentMarkdown, updatedAt = time))
        return existing.id
    }

    /** Returns the note id of the day, creating an empty note when needed (for attachments). */
    suspend fun ensureNote(date: LocalDate): Long {
        val epochDay = date.toEpochDay()
        val existing = noteDao.getByDate(epochDay)
        if (existing != null) return existing.id
        val time = now()
        return noteDao.insert(
            DailyNoteEntity(
                dateEpochDay = epochDay,
                contentMarkdown = "",
                createdAt = time,
                updatedAt = time,
            ),
        )
    }

    /** Removes the attachments and files of a note. Used when the note is emptied. */
    suspend fun deleteNoteAttachments(noteId: Long) {
        val attachments = attachmentDao?.getByNote(noteId).orEmpty()
        attachments.forEach { attachment ->
            attachmentDao?.hardDelete(attachment.id)
            filesDir?.let { File(it, attachment.filePath).delete() }
        }
    }

    suspend fun softDeleteNote(noteId: Long) {
        noteDao.softDelete(noteId, now())
    }

    suspend fun hardDeleteNote(noteId: Long) {
        noteDao.hardDelete(noteId)
    }
}
