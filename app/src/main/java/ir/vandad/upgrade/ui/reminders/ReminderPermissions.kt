package ir.vandad.upgrade.ui.reminders

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

enum class ReminderPermission {
    NOTIFICATIONS,
    EXACT_ALARM,
}

/** Checks and opens settings for the two permissions a reminder needs. */
object ReminderPermissions {

    /** Notification permission on Android 13+, or app notifications turned off by the user. */
    fun notificationsAllowed(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** Exact alarms need a permission on Android 12+; older versions allow them always. */
    fun exactAlarmAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return true
        return alarmManager.canScheduleExactAlarms()
    }

    fun missing(context: Context): List<ReminderPermission> = buildList {
        if (!notificationsAllowed(context)) add(ReminderPermission.NOTIFICATIONS)
        if (!exactAlarmAllowed(context)) add(ReminderPermission.EXACT_ALARM)
    }

    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            appDetailsIntent(context)
        }
        startSafely(context, intent)
    }

    fun openExactAlarmSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
        } else {
            appDetailsIntent(context)
        }
        startSafely(context, intent)
    }

    private fun appDetailsIntent(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))

    private fun startSafely(context: Context, intent: Intent) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            // No settings screen to open on this device. Nothing else to do.
        }
    }

    /** Permission name used by the system runtime request. */
    const val NOTIFICATION_PERMISSION = Manifest.permission.POST_NOTIFICATIONS
}
