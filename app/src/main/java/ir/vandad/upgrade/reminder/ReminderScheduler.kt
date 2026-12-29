package ir.vandad.upgrade.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import ir.vandad.upgrade.data.local.entity.TaskEntity

/**
 * Schedules task reminders with AlarmManager.
 * Every reminder time of a task gets its own alarm and its own PendingIntent,
 * so several alarms of one task never replace each other.
 */
class ReminderScheduler(private val context: Context) {

    private val alarmManager: AlarmManager? = context.getSystemService(AlarmManager::class.java)

    /**
     * Cancels all old alarms of the task and schedules the next alarm of every
     * time slot. Uses exact alarms when allowed and falls back to inexact alarms otherwise.
     * Exact alarms fire on time even in Doze; inexact alarms can be delivered up to an
     * hour late on Android 12+.
     */
    fun schedule(task: TaskEntity, nowMillis: Long = System.currentTimeMillis()) {
        cancelAlarms(task.id)
        val triggers = ReminderPlanner.nextTriggers(task, nowMillis)
        val manager = alarmManager ?: return
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        triggers.forEach { trigger ->
            val pendingIntent = pendingIntent(task.id, trigger.slot)
            if (canExact) {
                try {
                    manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.atMillis, pendingIntent)
                } catch (_: SecurityException) {
                    // Exact alarm access can be revoked between the check and this call.
                    // Schedule the reminder anyway, even if it may arrive a little late.
                    manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.atMillis, pendingIntent)
                }
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.atMillis, pendingIntent)
            }
        }
    }

    /** Cancels all alarms and the shown notifications of a task. */
    fun cancel(taskId: Long) {
        cancelAlarms(taskId)
        for (slot in 0 until ReminderPlanner.MAX_TIMES) {
            ReminderNotifier.cancel(context, ReminderNotifier.notificationId(taskId, slot))
        }
    }

    /** Schedules all tasks again, for example after a reboot or an app update. */
    fun scheduleAll(tasks: List<TaskEntity>) {
        tasks.forEach { schedule(it) }
    }

    private fun cancelAlarms(taskId: Long) {
        for (slot in 0 until ReminderPlanner.MAX_TIMES) {
            cancelAlarm(taskId, slot)
        }
    }

    private fun cancelAlarm(taskId: Long, slot: Int) {
        val manager = alarmManager ?: return
        val existing = PendingIntent.getBroadcast(
            context,
            requestCode(taskId, slot),
            remindIntent(taskId, slot),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (existing != null) {
            manager.cancel(existing)
            existing.cancel()
        }
    }

    private fun pendingIntent(taskId: Long, slot: Int): PendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode(taskId, slot),
        remindIntent(taskId, slot),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun remindIntent(taskId: Long, slot: Int): Intent =
        Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_REMIND
            putExtra(ReminderNotifier.EXTRA_TASK_ID, taskId)
            putExtra(ReminderNotifier.EXTRA_SLOT, slot)
        }

    companion object {
        const val ACTION_REMIND = "ir.vandad.upgrade.action.REMIND"

        /** Stable request code of one alarm: 4 low bits hold the slot (0..15). */
        fun requestCode(taskId: Long, slot: Int): Int =
            ((taskId.toInt() and 0x07FFFFFF) shl 4) or (slot and 0x0F)
    }
}
