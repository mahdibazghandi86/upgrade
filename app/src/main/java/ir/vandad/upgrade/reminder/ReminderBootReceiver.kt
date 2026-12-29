package ir.vandad.upgrade.reminder

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ir.vandad.upgrade.UpgradeApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Schedules all open future reminders again after a reboot, an app update or
 * a change in the exact alarm access, because Android drops all alarms after a
 * reboot and update, and alarms set before the permission can only be inexact.
 */
class ReminderBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val handled = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        if (!handled) return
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
