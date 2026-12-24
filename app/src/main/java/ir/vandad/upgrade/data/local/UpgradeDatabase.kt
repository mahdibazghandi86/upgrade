package ir.vandad.upgrade.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import ir.vandad.upgrade.data.local.dao.ActivityDao
import ir.vandad.upgrade.data.local.dao.AttachmentDao
import ir.vandad.upgrade.data.local.dao.DailyNoteDao
import ir.vandad.upgrade.data.local.dao.ProjectDao
import ir.vandad.upgrade.data.local.dao.StageDao
import ir.vandad.upgrade.data.local.dao.TaskDao
import ir.vandad.upgrade.data.local.entity.ActivityEntryEntity
import ir.vandad.upgrade.data.local.entity.AttachmentEntity
import ir.vandad.upgrade.data.local.entity.DailyNoteEntity
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.local.entity.StageEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity

@Database(
    entities = [
        ProjectEntity::class,
        StageEntity::class,
        TaskEntity::class,
        DailyNoteEntity::class,
        AttachmentEntity::class,
        ActivityEntryEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class UpgradeDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun stageDao(): StageDao
    abstract fun taskDao(): TaskDao
    abstract fun dailyNoteDao(): DailyNoteDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun activityDao(): ActivityDao

    companion object {
        const val NAME = "upgrade.db"
    }
}
