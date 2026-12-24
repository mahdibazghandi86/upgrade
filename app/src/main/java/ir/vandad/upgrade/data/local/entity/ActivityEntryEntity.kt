package ir.vandad.upgrade.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Number of tasks completed on one day (Gregorian epoch day), for the GitHub-style heatmap.
 */
@Entity(
    tableName = "activity_entries",
    indices = [Index(value = ["dateEpochDay"], unique = true)],
)
data class ActivityEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val completedCount: Int = 0,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)
