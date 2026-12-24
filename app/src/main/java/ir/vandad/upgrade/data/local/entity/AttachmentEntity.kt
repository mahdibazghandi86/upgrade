package ir.vandad.upgrade.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import ir.vandad.upgrade.data.model.AttachmentType

/**
 * A file or image stored in the app's internal storage.
 * It belongs to a daily note, a task, or both.
 *
 * @property filePath path relative to the app files directory.
 * @property sizeBytes file size in bytes.
 */
@Entity(
    tableName = "attachments",
    foreignKeys = [
        ForeignKey(
            entity = DailyNoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["dailyNoteId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("dailyNoteId"), Index("taskId")],
)
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val filePath: String,
    val type: AttachmentType,
    val name: String,
    val sizeBytes: Long = 0,
    val mimeType: String? = null,
    val dailyNoteId: Long? = null,
    val taskId: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)
