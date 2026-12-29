package ir.vandad.upgrade.ui.components

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import ir.vandad.upgrade.UpgradeApplication
import ir.vandad.upgrade.data.model.ReminderMode
import ir.vandad.upgrade.reminder.ReminderNotifier
import ir.vandad.upgrade.reminder.ReminderReceiver
import ir.vandad.upgrade.reminder.ReminderScheduler
import ir.vandad.upgrade.ui.reminders.ReminderPermissions
import ir.vandad.upgrade.ui.theme.UpgradeTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlarmManager
import java.time.LocalDate
import java.time.ZoneId

/**
 * Checks the permission path of the reminder form: with notifications turned off
 * (the state of a fresh Android 13+ install), turning the reminder switch on must
 * open the permission explanation and ask Android for POST_NOTIFICATIONS.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h1180dp-xxhdpi")
class ReminderPermissionFlowTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.now()

    private fun disableNotifications(activity: ComponentActivity) {
        val app = RuntimeEnvironment.getApplication() as UpgradeApplication
        shadowOf(app.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(false)
        shadowOf(activity.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(false)
    }

    @Test
    fun enablingReminderWithoutNotificationPermissionAsksForIt() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val activity = composeRule.activity
        disableNotifications(activity)
        assertFalse("Notifications must be off for this test", ReminderPermissions.notificationsAllowed(activity))

        val state = TaskEditorState(
            initial = null,
            today = today,
            initialProjectId = null,
            initialDate = today,
            initialStageId = null,
        ).apply { title = "تسک آزمایشی" }

        composeRule.setContent {
            UpgradeTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    TaskEditorCard(
                        state = state,
                        projects = emptyList(),
                        stages = emptyList(),
                        today = today,
                        onDismiss = { },
                        onSave = { },
                        onDelete = null,
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // The first switch of the form is the reminder switch.
        composeRule.onAllNodes(isToggleable())[0].performClick()
        composeRule.waitForIdle()
        assertTrue(state.reminderEnabled)

        composeRule.onNodeWithText("اجازه یادآوری").assertExists()
        composeRule.onNodeWithText("اجازه بده").performClick()
        composeRule.waitForIdle()

        val request = shadowOf(activity).lastRequestedPermission
        assertNotNull("The app must ask Android for the notification permission", request)
        assertTrue(
            "The request must contain POST_NOTIFICATIONS",
            request.requestedPermissions.contains(Manifest.permission.POST_NOTIFICATIONS),
        )
    }

    @Test
    fun formValuesSaveReminderAndScheduleAlarmAndShowNotification() = runBlocking {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val app: UpgradeApplication = RuntimeEnvironment.getApplication() as UpgradeApplication
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadowOf(app.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(true)

        val tomorrow = today.plusDays(1)
        val state = TaskEditorState(
            initial = null,
            today = today,
            initialProjectId = null,
            initialDate = tomorrow,
            initialStageId = null,
        ).apply {
            title = "تسک آزمایشی"
            reminderEnabled = true
            reminderHour = 9
            reminderMinute = 30
        }
        val form = state.toFormData(emptyList())
        assertEquals(ReminderMode.ONCE, form.reminderMode)
        val expectedAt = tomorrow.atTime(9, 30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals(expectedAt, form.reminderAtMillis)

        val id = app.taskRepository.addTask(
            title = form.title,
            dueDate = form.dueDate,
            reminderAtMillis = form.reminderAtMillis,
            reminderMode = form.reminderMode,
            reminderTimes = form.reminderTimes,
        )
        val alarmManager = app.getSystemService(AlarmManager::class.java)
        val reminderAlarms = shadowOf(alarmManager).scheduledAlarms.filter { alarm ->
            shadowOf(alarm.operation!!).savedIntent?.component ==
                ComponentName(app, ReminderReceiver::class.java)
        }
        assertEquals(1, reminderAlarms.size)
        assertEquals(expectedAt, reminderAlarms.first().triggerAtTime)
        val intent = shadowOf(reminderAlarms.first().operation!!).savedIntent!!
        assertEquals(ReminderScheduler.ACTION_REMIND, intent.action)
        assertEquals(id, intent.getLongExtra(ReminderNotifier.EXTRA_TASK_ID, -1L))

        // Deliver the reminder broadcast the same way the system does.
        app.sendBroadcast(intent)
        shadowOf(android.os.Looper.getMainLooper()).idle()
        val notificationManager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val deadline = System.currentTimeMillis() + 3_000L
        while (System.currentTimeMillis() < deadline && shadowOf(notificationManager).allNotifications.isEmpty()) {
            Thread.sleep(20)
        }
        assertEquals(1, shadowOf(notificationManager).allNotifications.size)
    }
}
