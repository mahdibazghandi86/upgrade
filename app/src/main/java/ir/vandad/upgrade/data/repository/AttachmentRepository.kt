package ir.vandad.upgrade.data.repository

import ir.vandad.upgrade.data.local.dao.AttachmentDao
import ir.vandad.upgrade.data.local.entity.AttachmentEntity
import ir.vandad.upgrade.data.model.AttachmentType
import kotlinx.coroutines.flow.Flow
import java.io.File

/** Files and images attached to a daily note or a task. */
class AttachmentRepository(
    private val attachmentDao: AttachmentDao,
    private val filesDir: File? = null,
    private val now: () -> Long = System::currentTimeMillis,
) {
    fun observeByNote(noteId: Long): Flow<List<AttachmentEntity>> =
        attachmentDao.observeByNote(noteId)

    fun observeByTask(taskId: Long): Flow<List<AttachmentEntity>> =
        attachmentDao.observeByTask(taskId)

    suspend fun addAttachment(
        filePath: String,
        type: AttachmentType,
        name: String,
        sizeBytes: Long = 0,
        mimeType: String? = null,
        dailyNoteId: Long? = null,
        taskId: Long? = null,
    ): Long {
        require(dailyNoteId != null || taskId != null) {
            "An attachment must belong to a daily note or a task"
        }
        val time = now()
        return attachmentDao.insert(
            AttachmentEntity(
                filePath = filePath,
                type = type,
                name = name,
                sizeBytes = sizeBytes,
                mimeType = mimeType,
                dailyNoteId = dailyNoteId,
                taskId = taskId,
                createdAt = time,
                updatedAt = time,
            ),
        )
    }

    suspend fun updateAttachment(attachment: AttachmentEntity) {
        attachmentDao.update(attachment.copy(updatedAt = now()))
    }

    /**
     * Deletes the attachment record and its copied file from app storage.
     * Returns false if the attachment does not exist.
     */
    suspend fun deleteAttachment(attachmentId: Long): Boolean {
        val attachment = attachmentDao.getById(attachmentId) ?: return false
        attachmentDao.hardDelete(attachmentId)
        filesDir?.let { dir ->
            val file = File(dir, attachment.filePath)
            if (file.exists()) file.delete()
        }
        return true
    }

    suspend fun softDeleteAttachment(attachmentId: Long) {
        attachmentDao.softDelete(attachmentId, now())
    }

    suspend fun hardDeleteAttachment(attachmentId: Long) {
        attachmentDao.hardDelete(attachmentId)
    }
}
