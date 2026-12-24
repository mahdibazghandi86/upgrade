package ir.vandad.upgrade.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import ir.vandad.upgrade.data.model.RecurrenceType
import ir.vandad.upgrade.data.model.ReminderMode
import ir.vandad.upgrade.data.model.weekdaysToMask
import ir.vandad.upgrade.ui.theme.UpgradeColors
import ir.vandad.upgrade.ui.theme.UpgradeTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Renders the task form with the new reminder section (several times a day,
 * weekly task) on the JVM (Robolectric) and writes screenshots/reminder_form.jpg.
 * Not part of the app.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h1180dp-xxhdpi")
class ReminderFormScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 12, 24) // پنجشنبه ۳ دی ۱۴۰۵

    @Test
    fun reminderSectionInTaskForm() {
        val state = TaskEditorState(
            initial = null,
            today = today,
            initialProjectId = null,
            initialDate = today,
            initialStageId = null,
        ).apply {
            title = "جلسه پروژه"
            description = "هماهنگی کارهای هفته"
            priority = ir.vandad.upgrade.data.model.Priority.HIGH
            reminderEnabled = true
            selectReminderMode(ReminderMode.MULTIPLE)
            reminderTimes.clear()
            reminderTimes.add(9 * 60)
            reminderTimes.add(14 * 60)
            reminderTimes.add(20 * 60)
            recurrenceType = RecurrenceType.WEEKLY_DAYS
            weeklyMask = weekdaysToMask(setOf(DayOfWeek.SATURDAY, DayOfWeek.MONDAY))
        }

        composeRule.setContent {
            UpgradeTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(UpgradeColors.Background)
                        .padding(12.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    TaskEditorCard(
                        state = state,
                        projects = emptyList(),
                        stages = emptyList(),
                        today = today,
                        onDismiss = { },
                        onSave = { },
                        onDelete = null,
                        modifier = Modifier.width(380.dp),
                        maxFieldsHeight = 1040.dp,
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(600)
        composeRule.waitForIdle()

        val view: View = composeRule.activity.window.decorView
        if (view.width == 0 || view.height == 0) {
            view.measure(
                View.MeasureSpec.makeMeasureSpec(1233, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(3540, View.MeasureSpec.EXACTLY),
            )
            view.layout(0, 0, 1233, 3540)
        }
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * 0.72).toInt(),
            (bitmap.height * 0.72).toInt(),
            true,
        )
        val dir = File(System.getProperty("screenshot.dir") ?: "screenshots").apply { mkdirs() }
        val file = File(dir, "reminder_form.jpg")
        FileOutputStream(file).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 55, out)
        }
        assertTrue("Screenshot is empty: $file", file.length() > 0 && bitmap.width > 0)
    }
}
