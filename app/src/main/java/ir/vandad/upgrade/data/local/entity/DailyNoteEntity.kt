package ir.vandad.upgrade.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One markdown note per day. [dateEpochDay] is a Gregorian epoch day and unique.
 */
@Entity(
    tableName = "daily_notes",
    indices = [Index(value = ["dateEpochDay"], unique = true)],
)
data class DailyNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val contentMarkdown: String = "",
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)
