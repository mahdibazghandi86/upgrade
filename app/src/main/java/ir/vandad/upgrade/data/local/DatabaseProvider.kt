package ir.vandad.upgrade.data.local

import android.content.Context
import androidx.room.Room

/** Single app-wide Room database instance. */
object DatabaseProvider {
    @Volatile
    private var instance: UpgradeDatabase? = null

    fun get(context: Context): UpgradeDatabase =
        instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                UpgradeDatabase::class.java,
                UpgradeDatabase.NAME,
            )
                .addMigrations(UpgradeDatabase.MIGRATION_1_2, UpgradeDatabase.MIGRATION_2_3)
                .build()
                .also { instance = it }
        }
}
