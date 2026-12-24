package ir.vandad.upgrade.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import ir.vandad.upgrade.data.model.ProgressStyle

/**
 * A staged project. Rows are soft-deleted by setting [deletedAt].
 *
 * @property colorArgb color as ARGB long, for example 0xFF58A6FF.
 * @property icon key of the project icon.
 */
@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val colorArgb: Long = 0xFF58A6FF,
    val icon: String = "folder",
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    val progressStyle: ProgressStyle = ProgressStyle.CIRCLE,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)
