package ir.vandad.upgrade.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ir.vandad.upgrade.UpgradeApplication
import ir.vandad.upgrade.data.model.ReminderMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Receives the alarm of one reminder slot and shows its notification. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ReminderScheduler.ACTION_REMIND) return
        val taskId = intent.getLongExtra(ReminderNotifier.EXTRA_TASK_ID, -1L)
        val slot = intent.getIntExtra(ReminderNotifier.EXTRA_SLOT, 0)
        if (taskId <= 0L) return

        val pendingResult = goAsync()
        val app = context.applicationContext as? UpgradeApplication
        if (app == null) {
            pendingResult.finish()
            return
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val task = app.taskRepository.getTask(taskId)
                if (task != null &&
                    !task.isCompleted &&
                    task.reminderMode != ReminderMode.NONE &&
                    task.reminderAtMillis != null
                ) {
                    val projectTitle = task.projectId?.let { app.projectRepository.getProject(it)?.title }
                    ReminderNotifier.show(context, task, projectTitle, slot)
                    // Daily and multiple reminders set the next alarm of every slot.
                    if (task.reminderMode != ReminderMode.ONCE) {
                        app.reminderScheduler.schedule(task)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
