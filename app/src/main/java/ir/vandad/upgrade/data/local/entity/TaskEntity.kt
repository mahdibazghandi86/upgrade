package ir.vandad.upgrade.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import ir.vandad.upgrade.data.model.Priority
import ir.vandad.upgrade.data.model.TaskRecurrence

/**
 * A task. Dates are stored in Gregorian form:
 * - [dueDateEpochDay] and the recurrence end date are epoch days (timezone free),
 * - [reminderAtMillis] and [completedAtMillis] are epoch milliseconds.
 *
 * @property report optional completion report text.
 */
@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = StageEntity::class,
            parentColumns = ["id"],
            childColumns = ["stageId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index("projectId"),
        Index("stageId"),
        Index("dueDateEpochDay"),
        Index("isCompleted"),
    ],
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val dueDateEpochDay: Long? = null,
    val reminderAtMillis: Long? = null,
    val priority: Priority = Priority.MEDIUM,
    val isCompleted: Boolean = false,
    val projectId: Long? = null,
    val stageId: Long? = null,
    val report: String? = null,
    val reportRequired: Boolean = false,
    val completedAtMillis: Long? = null,
    val sortOrder: Int = 0,
    @Embedded(prefix = "recurrence_") val recurrence: TaskRecurrence = TaskRecurrence(),
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)
