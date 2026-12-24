package ir.vandad.upgrade

import android.app.Application
import ir.vandad.upgrade.data.local.DatabaseProvider
import ir.vandad.upgrade.data.repository.ActivityRepository
import ir.vandad.upgrade.data.repository.AttachmentImporter
import ir.vandad.upgrade.data.repository.AttachmentRepository
import ir.vandad.upgrade.data.repository.AttachmentStore
import ir.vandad.upgrade.data.repository.NoteRepository
import ir.vandad.upgrade.data.repository.ProjectRepository
import ir.vandad.upgrade.data.repository.SearchRepository
import ir.vandad.upgrade.data.repository.TaskRepository
import ir.vandad.upgrade.data.settings.SettingsRepository
import ir.vandad.upgrade.reminder.ReminderScheduler
import ir.vandad.upgrade.widget.WidgetUpdater

/** Holds the app-wide database and repositories. */
class UpgradeApplication : Application() {
    val database by lazy { DatabaseProvider.get(this) }
    val settings by lazy { SettingsRepository(this) }
    val reminderScheduler by lazy { ReminderScheduler(this) }
    val attachmentStore by lazy { AttachmentStore(filesDir) }
    val projectRepository by lazy {
        ProjectRepository(database.projectDao(), database.stageDao(), database.taskDao())
    }
    val taskRepository by lazy {
        TaskRepository(
            database = database,
            taskDao = database.taskDao(),
            activityDao = database.activityDao(),
            reminderScheduler = reminderScheduler,
            onTasksChanged = { WidgetUpdater.updateAll(this@UpgradeApplication) },
        )
    }
    val attachmentRepository by lazy {
        AttachmentRepository(database.attachmentDao(), filesDir = filesDir)
    }
    val attachmentImporter by lazy {
        AttachmentImporter(this, attachmentStore, attachmentRepository)
    }
    val noteRepository by lazy {
        NoteRepository(
            noteDao = database.dailyNoteDao(),
            attachmentDao = database.attachmentDao(),
            filesDir = filesDir,
        )
    }
    val searchRepository by lazy {
        SearchRepository(database.taskDao(), database.dailyNoteDao())
    }
    val activityRepository by lazy { ActivityRepository(database.activityDao()) }
}
