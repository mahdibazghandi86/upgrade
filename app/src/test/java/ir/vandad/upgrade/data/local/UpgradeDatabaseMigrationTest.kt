package ir.vandad.upgrade.data.local

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.Priority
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
 * Builds a real version 1 database from the exported Room schema, opens it
 * with Room at version 2 and the 1 -> 2 migration, and checks that old rows
 * are kept and the new reportRequired column works.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UpgradeDatabaseMigrationTest {

    @Test
    fun migrate1To2KeepsRowsAndAddsReportRequired() {
        runBlocking { migrate() }
    }

    private suspend fun migrate() {
        val context = RuntimeEnvironment.getApplication()
        val dbName = "migration-test.db"
        context.deleteDatabase(dbName)

        val schema = JSONObject(readSchemaV1()).getJSONObject("database")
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
        sqlite.execSQL(
            """
            INSERT INTO tasks (id, title, description, dueDateEpochDay, reminderAtMillis, priority, isCompleted,
                projectId, stageId, report, completedAtMillis, sortOrder, createdAt, updatedAt, deletedAt,
                recurrence_type, recurrence_weekdaysMask, recurrence_endEpochDay)
            VALUES (7, 'تسک قدیمی', 'شرح قدیمی', 20770, 1766500000000, 'HIGH', 0,
                NULL, NULL, NULL, NULL, 0, 1, 1, NULL, 'NONE', 0, NULL)
            """.trimIndent(),
        )
        sqlite.version = 1
        sqlite.close()

        val db = Room.databaseBuilder(context, UpgradeDatabase::class.java, dbName)
            .addMigrations(UpgradeDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()

        // Old row is kept and the new column has its default value.
        val oldTask = db.taskDao().getById(7)
        assertNotNull(oldTask)
        assertEquals("تسک قدیمی", oldTask!!.title)
        assertEquals(Priority.HIGH, oldTask.priority)
        assertEquals(20770L, oldTask.dueDateEpochDay)
        assertEquals(1766500000000L, oldTask.reminderAtMillis)
        assertFalse(oldTask.reportRequired)

        // New column accepts true and is read back.
        val newId = db.taskDao().insert(
            TaskEntity(
                title = "تسک جدید",
                reportRequired = true,
                createdAt = 2,
                updatedAt = 2,
            ),
        )
        assertTrue(db.taskDao().getById(newId)!!.reportRequired)
        assertEquals(2, db.taskDao().observeAll().first().size)

        db.close()
        context.deleteDatabase(dbName)
    }

    private fun readSchemaV1(): String {
        val relative = "schemas/ir.vandad.upgrade.data.local.UpgradeDatabase/1.json"
        val candidates = listOf(File(relative), File("app/$relative"))
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Schema 1.json not found in: ${candidates.map { it.absolutePath }}")
        return file.readText()
    }
}
