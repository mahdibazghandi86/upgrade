package ir.vandad.upgrade.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ir.vandad.upgrade.UpgradeApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Schedules all open future reminders again after a reboot or an app update,
 * because Android drops all alarms in those cases.
 */
class ReminderBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pendingResult = goAsync()
        val app = context.applicationContext as? UpgradeApplication
        if (app == null) {
            pendingResult.finish()
            return
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val tasks = app.taskRepository.getReminderTasks()
                app.reminderScheduler.scheduleAll(tasks)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
