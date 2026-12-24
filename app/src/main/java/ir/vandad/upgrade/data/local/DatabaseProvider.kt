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
            ).build().also { instance = it }
        }
}
