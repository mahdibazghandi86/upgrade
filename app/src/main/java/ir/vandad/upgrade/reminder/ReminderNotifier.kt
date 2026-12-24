package ir.vandad.upgrade.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import ir.vandad.upgrade.MainActivity
import ir.vandad.upgrade.R
import ir.vandad.upgrade.data.local.entity.TaskEntity
import java.time.LocalDate

/** Builds and shows the reminder notification. */
object ReminderNotifier {
    const val CHANNEL_ID = "reminders"
    const val ACTION_OPEN_TASK = "ir.vandad.upgrade.action.OPEN_TASK"
    const val EXTRA_TASK_ID = "ir.vandad.upgrade.extra.TASK_ID"
    const val EXTRA_SLOT = "ir.vandad.upgrade.extra.REMINDER_SLOT"
    const val EXTRA_EPOCH_DAY = "ir.vandad.upgrade.extra.EPOCH_DAY"

    /** Notification id of one reminder slot; matches the alarm request code. */
    fun notificationId(taskId: Long, slot: Int): Int = ReminderScheduler.requestCode(taskId, slot)

    /** Creates the reminders channel (high importance) if it does not exist yet. */
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "یادآوری‌ها",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "یادآوری تسک‌ها در زمان تعیین‌شده"
        }
        manager.createNotificationChannel(channel)
    }

    /** Shows a reminder with the task title, and the project name when the task has one. */
    fun show(context: Context, task: TaskEntity, projectTitle: String?, slot: Int = 0) {
        ensureChannel(context)
        val dayForOpen = task.dueDateEpochDay ?: LocalDate.now().toEpochDay()
        val openIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_TASK
            putExtra(EXTRA_TASK_ID, task.id)
            putExtra(EXTRA_EPOCH_DAY, dayForOpen)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            task.id.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(task.title)
            .setContentText(projectTitle?.takeIf { it.isNotBlank() } ?: "یادآوری تسک")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
        try {
            NotificationManagerCompat.from(context).notify(notificationId(task.id, slot), builder.build())
        } catch (_: SecurityException) {
            // Notification permission was denied. Nothing else to do here.
        }
    }

    fun cancel(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }
}
