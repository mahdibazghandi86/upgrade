package ir.vandad.upgrade

import android.app.Application
import ir.vandad.upgrade.data.local.DatabaseProvider
import ir.vandad.upgrade.data.repository.ActivityRepository
import ir.vandad.upgrade.data.repository.NoteRepository
import ir.vandad.upgrade.data.repository.ProjectRepository
import ir.vandad.upgrade.data.repository.TaskRepository
import ir.vandad.upgrade.data.settings.SettingsRepository
import ir.vandad.upgrade.reminder.ReminderScheduler

/** Holds the app-wide database and repositories. */
class UpgradeApplication : Application() {
    val database by lazy { DatabaseProvider.get(this) }
    val settings by lazy { SettingsRepository(this) }
    val reminderScheduler by lazy { ReminderScheduler(this) }
    val projectRepository by lazy {
        ProjectRepository(database.projectDao(), database.stageDao(), database.taskDao())
    }
    val taskRepository by lazy {
        TaskRepository(
            database = database,
            taskDao = database.taskDao(),
            activityDao = database.activityDao(),
            reminderScheduler = reminderScheduler,
        )
    }
    val noteRepository by lazy { NoteRepository(database.dailyNoteDao()) }
    val activityRepository by lazy { ActivityRepository(database.activityDao()) }
}
