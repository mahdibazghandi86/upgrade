package ir.vandad.upgrade.data.local

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.Priority
import ir.vandad.upgrade.data.model.ReminderMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * Builds real old databases from the exported Room schemas, opens them with the
 * current Room version and migrations, and checks that old rows are kept and the
 * new columns work.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UpgradeDatabaseMigrationTest {

    @Test
    fun migrate1To3KeepsRowsAndAddsReportRequiredAndReminderFields() {
        runBlocking { migrateFrom(version = 1, dbName = "migration-1-3.db") }
    }

    @Test
    fun migrate2To3KeepsRowsAndAddsReminderMode() {
        runBlocking { migrateFrom(version = 2, dbName = "migration-2-3.db") }
    }

    private suspend fun migrateFrom(version: Int, dbName: String) {
        val context = RuntimeEnvironment.getApplication()
        context.deleteDatabase(dbName)

        val schema = JSONObject(readSchema(version)).getJSONObject("database")
        val dbFile = context.getDatabasePath(dbName).apply { parentFile?.mkdirs() }
        val sqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        val entities = schema.getJSONArray("entities")
        for (i in 0 until entities.length()) {
            val entity = entities.getJSONObject(i)
            val table = entity.getString("tableName")
            sqlite.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
            val indices = entity.optJSONArray("indices")
            if (indices != null) {
                for (j in 0 until indices.length()) {
                    sqlite.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
        }
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
        sqlite.execSQL(
            "INSERT OR REPLACE INTO room_master_table (id, identity_hash) VALUES(42, '${schema.getString("identityHash")}')",
        )
        val reportColumn = if (version >= 2) "reportRequired, " else ""
        val reportValue = if (version >= 2) "0, " else ""
        sqlite.execSQL(
            """
            INSERT INTO tasks (id, title, description, dueDateEpochDay, reminderAtMillis, priority, isCompleted,
                projectId, stageId, report, ${reportColumn}completedAtMillis, sortOrder, createdAt, updatedAt, deletedAt,
                recurrence_type, recurrence_weekdaysMask, recurrence_endEpochDay)
            VALUES (7, 'تسک قدیمی', 'شرح قدیمی', 20770, 1766500000000, 'HIGH', 0,
                NULL, NULL, NULL, ${reportValue}NULL, 0, 1, 1, NULL, 'NONE', 0, NULL)
            """.trimIndent(),
        )
        // A second old task without any reminder.
        sqlite.execSQL(
            """
            INSERT INTO tasks (id, title, description, dueDateEpochDay, reminderAtMillis, priority, isCompleted,
                projectId, stageId, report, ${reportColumn}completedAtMillis, sortOrder, createdAt, updatedAt, deletedAt,
                recurrence_type, recurrence_weekdaysMask, recurrence_endEpochDay)
            VALUES (8, 'تسک بی‌یادآوری', '', NULL, NULL, 'LOW', 0,
                NULL, NULL, NULL, ${reportValue}NULL, 0, 1, 1, NULL, 'NONE', 0, NULL)
            """.trimIndent(),
        )
        sqlite.version = version
        sqlite.close()

        val db = Room.databaseBuilder(context, UpgradeDatabase::class.java, dbName)
            .addMigrations(UpgradeDatabase.MIGRATION_1_2, UpgradeDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        // Old rows are kept.
        val oldTask = db.taskDao().getById(7)
        assertNotNull(oldTask)
        assertEquals("تسک قدیمی", oldTask!!.title)
        assertEquals(Priority.HIGH, oldTask.priority)
        assertEquals(20770L, oldTask.dueDateEpochDay)
        assertEquals(1766500000000L, oldTask.reminderAtMillis)
        assertFalse(oldTask.reportRequired)
        // A task that had a reminder time becomes a one-time reminder.
        assertEquals(ReminderMode.ONCE, oldTask.reminderMode)
        assertEquals("", oldTask.reminderTimes)

        val noReminder = db.taskDao().getById(8)!!
        assertEquals(ReminderMode.NONE, noReminder.reminderMode)
        assertEquals("", noReminder.reminderTimes)

        // New columns accept values and are read back.
        val newId = db.taskDao().insert(
            TaskEntity(
                title = "تسک جدید",
                reportRequired = true,
                reminderMode = ReminderMode.MULTIPLE,
                reminderTimes = "540,840",
                createdAt = 2,
                updatedAt = 2,
            ),
        )
        val saved = db.taskDao().getById(newId)!!
        assertTrue(saved.reportRequired)
        assertEquals(ReminderMode.MULTIPLE, saved.reminderMode)
        assertEquals("540,840", saved.reminderTimes)
        assertEquals(3, db.taskDao().observeAll().first().size)

        db.close()
        context.deleteDatabase(dbName)
    }

    private fun readSchema(version: Int): String {
        val relative = "schemas/ir.vandad.upgrade.data.local.UpgradeDatabase/$version.json"
        val candidates = listOf(File(relative), File("app/$relative"))
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Schema $version.json not found in: ${candidates.map { it.absolutePath }}")
        return file.readText()
    }
}
