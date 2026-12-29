package ir.vandad.upgrade.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import ir.vandad.upgrade.MainActivity
import ir.vandad.upgrade.UpgradeApplication
import ir.vandad.upgrade.data.model.ReminderMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.time.LocalDate
import java.time.ZoneId

/**
 * End to end check of the reminder flow on the JVM:
 * task saved in the database -> alarm scheduled in AlarmManager -> alarm fires ->
 * ReminderReceiver shows a real notification in the reminders channel.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReminderFlowTest {

    private val app: UpgradeApplication = RuntimeEnvironment.getApplication() as UpgradeApplication
    private val alarmManager: AlarmManager = app.getSystemService(AlarmManager::class.java)
    private val notificationManager: NotificationManager = app.getSystemService(NotificationManager::class.java)
    private val shadowAlarm = shadowOf(alarmManager)
    private val shadowNotifications = shadowOf(notificationManager)
    private val zone: ZoneId = ZoneId.systemDefault()

    @Before
    fun grantNotificationPermission() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        // Robolectric keeps the database and the alarms between tests of one class.
        runBlocking(Dispatchers.IO) { app.database.clearAllTables() }
        shadowAlarm.scheduledAlarms.forEach { alarm -> alarm.operation?.let(alarmManager::cancel) }
    }

    @After
    fun restoreExactAlarmPermission() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    private fun tomorrowAt(hour: Int, minute: Int = 0): Long =
        LocalDate.now().plusDays(1).atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

    /** Only the task reminder alarms; the widget keeps two unrelated backup alarms. */
    private fun reminderAlarms() = shadowAlarm.scheduledAlarms.filter { alarm ->
        shadowOf(alarm.operation!!).savedIntent?.component == ComponentName(app, ReminderReceiver::class.java)
    }

    private fun fireAlarm(operation: android.app.PendingIntent?) {
        assertNotNull("Alarm has no PendingIntent", operation)
        val intent = shadowOf(operation!!).savedIntent
        assertNotNull("Alarm has no saved intent", intent)
        // Deliver the broadcast the same way the system does, so goAsync() gets a PendingResult.
        app.sendBroadcast(intent)
        shadowOf(android.os.Looper.getMainLooper()).idle()
    }

    private fun awaitNotificationCount(expected: Int, timeoutMillis: Long = 3_000L): List<Notification> {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            val current = shadowNotifications.allNotifications
            if (current.size == expected) return current
            Thread.sleep(20)
        }
        return shadowNotifications.allNotifications
    }

    @Test
    fun savedTaskSchedulesAlarmThatShowsNotification() = runBlocking {
        val reminderAt = tomorrowAt(9, 30)
        val taskId = app.taskRepository.addTask(
            title = "جلسه پروژه",
            dueDate = LocalDate.now().plusDays(1),
            reminderAtMillis = reminderAt,
            reminderMode = ReminderMode.ONCE,
        )

        val alarms = reminderAlarms()
        assertEquals("One alarm must be scheduled for a one-time reminder", 1, alarms.size)
        val alarm = alarms.first()
        assertEquals(reminderAt, alarm.triggerAtTime)
        assertEquals(AlarmManager.RTC_WAKEUP, alarm.type)
        val alarmIntent = shadowOf(alarm.operation!!).savedIntent
        assertEquals(ComponentName(app, ReminderReceiver::class.java), alarmIntent.component)
        assertEquals(ReminderScheduler.ACTION_REMIND, alarmIntent.action)
        assertEquals(taskId, alarmIntent.getLongExtra(ReminderNotifier.EXTRA_TASK_ID, -1L))
        assertEquals(0, alarmIntent.getIntExtra(ReminderNotifier.EXTRA_SLOT, -1))

        fireAlarm(alarm.operation)
        val shown = awaitNotificationCount(1)
        assertEquals("The fired alarm must show exactly one notification", 1, shown.size)

        val channel = notificationManager.getNotificationChannel(ReminderNotifier.CHANNEL_ID)
        assertNotNull("Reminder channel must exist", channel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)

        val notification = shown.first()
        assertEquals("جلسه پروژه", notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("یادآوری تسک", notification.extras.getString(Notification.EXTRA_TEXT))
        val contentIntent = shadowOf(notification.contentIntent).savedIntent
        assertEquals(ComponentName(app, MainActivity::class.java), contentIntent.component)
        assertEquals(ReminderNotifier.ACTION_OPEN_TASK, contentIntent.action)
        assertEquals(
            LocalDate.now().plusDays(1).toEpochDay(),
            contentIntent.getLongExtra(ReminderNotifier.EXTRA_EPOCH_DAY, -1L),
        )
    }

    @Test
    fun dailyReminderShowsNotificationAndSchedulesNextDay() = runBlocking {
        val reminderAt = tomorrowAt(8, 15)
        val taskId = app.taskRepository.addTask(
            title = "ورزش صبحگاهی",
            dueDate = LocalDate.now().plusDays(1),
            reminderAtMillis = reminderAt,
            reminderMode = ReminderMode.DAILY,
        )
        assertEquals(1, reminderAlarms().size)

        fireAlarm(reminderAlarms().first().operation)
        val shown = awaitNotificationCount(1)
        assertEquals(1, shown.size)

        // Wait for the receiver to schedule the next day of the daily reminder.
        val stored = app.taskRepository.getTask(taskId)!!
        val nextExpected = ReminderPlanner.nextTriggers(stored, System.currentTimeMillis()).single().atMillis
        val deadline = System.currentTimeMillis() + 3_000L
        while (System.currentTimeMillis() < deadline &&
            reminderAlarms().none { it.triggerAtTime == nextExpected }
        ) {
            Thread.sleep(20)
        }
        val alarms = reminderAlarms()
        assertEquals("Daily reminder must schedule its next alarm", 1, alarms.size)
        assertEquals(nextExpected, alarms.first().triggerAtTime)
        assertTrue(taskId > 0)
    }

    @Test
    fun staleAlarmOfCompletedTaskShowsNothing() = runBlocking {
        val reminderAt = tomorrowAt(9, 0)
        val taskId = app.taskRepository.addTask(
            title = "تسک انجام‌شده",
            dueDate = LocalDate.now().plusDays(1),
            reminderAtMillis = reminderAt,
            reminderMode = ReminderMode.ONCE,
        )
        val alarm = reminderAlarms().first()
        app.taskRepository.setCompleted(taskId, true)
        assertTrue("Completing a task must cancel its alarms", reminderAlarms().isEmpty())

        fireAlarm(alarm.operation)
        Thread.sleep(300)
        assertTrue(
            "A completed task must not show a notification",
            shadowNotifications.allNotifications.isEmpty(),
        )
    }

    @Test
    fun channelIsCreatedWithHighImportance() {
        ReminderNotifier.ensureChannel(app)
        val channel = notificationManager.getNotificationChannel(ReminderNotifier.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)
    }

    @Test
    fun manifestRegistersReminderReceiversAndPermissions() {
        val flags = PackageManager.GET_PERMISSIONS or PackageManager.GET_RECEIVERS
        val info = app.packageManager.getPackageInfo(app.packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
        val permissions = info.requestedPermissions?.toSet() ?: emptySet()
        assertTrue(
            "POST_NOTIFICATIONS must be declared",
            permissions.contains(Manifest.permission.POST_NOTIFICATIONS),
        )
        assertTrue(
            "Exact alarm permission must be declared",
            permissions.contains(Manifest.permission.USE_EXACT_ALARM) ||
                permissions.contains(Manifest.permission.SCHEDULE_EXACT_ALARM),
        )
        assertTrue(
            "RECEIVE_BOOT_COMPLETED must be declared",
            permissions.contains(Manifest.permission.RECEIVE_BOOT_COMPLETED),
        )
        val receivers = info.receivers?.map { it.name } ?: emptyList()
        assertTrue(receivers.contains(ReminderReceiver::class.java.name))
        assertTrue(receivers.contains(ReminderBootReceiver::class.java.name))

        val bootReceivers = app.packageManager
            .queryBroadcastReceivers(Intent(Intent.ACTION_BOOT_COMPLETED), 0)
            .map { it.activityInfo.name }
        assertTrue(bootReceivers.contains(ReminderBootReceiver::class.java.name))
        val exactChangeReceivers = app.packageManager
            .queryBroadcastReceivers(Intent(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED), 0)
            .map { it.activityInfo.name }
        assertTrue(exactChangeReceivers.contains(ReminderBootReceiver::class.java.name))
    }

    private fun awaitReminderAlarmAt(expectedAt: Long) {
        val deadline = System.currentTimeMillis() + 3_000L
        while (System.currentTimeMillis() < deadline &&
            reminderAlarms().none { it.triggerAtTime == expectedAt }
        ) {
            Thread.sleep(20)
        }
    }

    @Test
    fun bootCompletedReschedulesReminders() = runBlocking {
        val reminderAt = tomorrowAt(7, 0)
        app.taskRepository.addTask(
            title = "یادآوری بعد از ری‌استارت",
            dueDate = LocalDate.now().plusDays(1),
            reminderAtMillis = reminderAt,
            reminderMode = ReminderMode.ONCE,
        )
        assertEquals(1, reminderAlarms().size)

        // Android drops every alarm on reboot.
        reminderAlarms().forEach { alarm -> alarm.operation?.let(alarmManager::cancel) }
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        assertTrue(reminderAlarms().isEmpty())

        app.sendBroadcast(Intent(Intent.ACTION_BOOT_COMPLETED))
        shadowOf(android.os.Looper.getMainLooper()).idle()

        awaitReminderAlarmAt(reminderAt)
        Thread.sleep(300)
        assertEquals(1, reminderAlarms().size)
        assertEquals(reminderAt, reminderAlarms().first().triggerAtTime)
    }

    @Test
    fun exactAlarmAccessChangeReschedulesReminders() = runBlocking {
        val reminderAt = tomorrowAt(6, 30)
        app.taskRepository.addTask(
            title = "یادآوری بعد از اجازه آلارم دقیق",
            dueDate = LocalDate.now().plusDays(1),
            reminderAtMillis = reminderAt,
            reminderMode = ReminderMode.ONCE,
        )
        reminderAlarms().forEach { alarm -> alarm.operation?.let(alarmManager::cancel) }
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        assertTrue(reminderAlarms().isEmpty())

        app.sendBroadcast(Intent(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED))
        shadowOf(android.os.Looper.getMainLooper()).idle()

        awaitReminderAlarmAt(reminderAt)
        assertEquals(1, reminderAlarms().size)
        assertEquals(reminderAt, reminderAlarms().first().triggerAtTime)
    }
}
