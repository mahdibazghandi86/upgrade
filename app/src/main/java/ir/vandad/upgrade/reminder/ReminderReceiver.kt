package ir.vandad.upgrade.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ir.vandad.upgrade.UpgradeApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Receives the alarm of a task and shows its reminder notification. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ReminderScheduler.ACTION_REMIND) return
        val taskId = intent.getLongExtra(ReminderNotifier.EXTRA_TASK_ID, -1L)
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
                if (task != null && !task.isCompleted && task.reminderAtMillis != null) {
                    val projectTitle = task.projectId?.let { app.projectRepository.getProject(it)?.title }
                    ReminderNotifier.show(context, task, projectTitle)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
