package ir.vandad.upgrade.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 3,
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

        /** Adds the report-required switch of a task. No data is removed. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN reportRequired INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Adds the reminder mode and the list of reminder times.
         * Old tasks with a reminder time become a one-time reminder. No data is removed.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN reminderMode TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE tasks ADD COLUMN reminderTimes TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE tasks SET reminderMode = 'ONCE' WHERE reminderAtMillis IS NOT NULL")
            }
        }
    }
}
