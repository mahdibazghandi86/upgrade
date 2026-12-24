package ir.vandad.upgrade.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import ir.vandad.upgrade.data.local.entity.TaskEntity

/**
 * Schedules task reminders with AlarmManager.
 * One stable PendingIntent per task, with the request code taken from the task id.
 */
class ReminderScheduler(private val context: Context) {

    private val alarmManager: AlarmManager? = context.getSystemService(AlarmManager::class.java)

    /**
     * Cancels the old alarm of the task and schedules the next one.
     * Uses an exact alarm when allowed, and falls back to an inexact alarm otherwise.
     */
    fun schedule(task: TaskEntity, nowMillis: Long = System.currentTimeMillis()) {
        cancelAlarm(task.id)
        val triggerAt = ReminderPlanner.nextTrigger(task, nowMillis) ?: return
        val manager = alarmManager ?: return
        val pendingIntent = pendingIntent(task.id)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        if (canExact) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    /** Cancels the alarm and the shown notification of a task. */
    fun cancel(taskId: Long) {
        cancelAlarm(taskId)
        ReminderNotifier.cancel(context, taskId)
    }

    /** Schedules all tasks again, for example after a reboot or an app update. */
    fun scheduleAll(tasks: List<TaskEntity>) {
        tasks.forEach { schedule(it) }
    }

    private fun cancelAlarm(taskId: Long) {
        val manager = alarmManager ?: return
        val existing = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            remindIntent(taskId),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (existing != null) {
            manager.cancel(existing)
            existing.cancel()
        }
    }

    private fun pendingIntent(taskId: Long): PendingIntent = PendingIntent.getBroadcast(
        context,
        taskId.toInt(),
        remindIntent(taskId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun remindIntent(taskId: Long): Intent =
        Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_REMIND
            putExtra(ReminderNotifier.EXTRA_TASK_ID, taskId)
        }

    companion object {
        const val ACTION_REMIND = "ir.vandad.upgrade.action.REMIND"
    }
}
