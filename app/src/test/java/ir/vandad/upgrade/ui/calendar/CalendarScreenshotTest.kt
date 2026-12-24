package ir.vandad.upgrade.ui.calendar

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.Priority
import ir.vandad.upgrade.data.model.ProgressStyle
import ir.vandad.upgrade.ui.theme.UpgradeTheme
import ir.vandad.upgrade.util.jalaliMonthTitle
import ir.vandad.upgrade.util.toPersianDayTitle
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * Renders the calendar tab with sample data on the JVM (Robolectric)
 * and writes screenshots/calendar.png. Not part of the app.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class CalendarScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val now = 1_766_500_000_000L
    private val today = LocalDate.of(2026, 12, 24) // پنجشنبه ۳ دی ۱۴۰۵
    private val year = 1405
    private val month = 10

    @Test
    fun calendarWithSampleData() {
        composeRule.setContent {
            UpgradeTheme {
                CalendarScreen(
                    state = sampleState(),
                    onPreviousMonth = { },
                    onNextMonth = { },
                    onGoToToday = { },
                    onSelectDate = { },
                    onOpenDay = { },
                    onToggleTask = { _, _ -> },
                    onDeleteTask = { },
                    onRestoreTask = { },
                    onAddTask = { _, _, _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()

        val view: View = composeRule.activity.window.decorView
        if (view.width == 0 || view.height == 0) {
            view.measure(
                View.MeasureSpec.makeMeasureSpec(1233, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2673, View.MeasureSpec.EXACTLY),
            )
            view.layout(0, 0, 1233, 2673)
        }
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))

        val dir = File(System.getProperty("screenshot.dir") ?: "screenshots").apply { mkdirs() }
        val file = File(dir, "calendar.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        assertTrue("Screenshot is empty: $file", file.length() > 0 && bitmap.width > 0)
    }

    private fun sampleState(): CalendarUiState {
        val counts = mapOf(
            today.toEpochDay() to DayTaskCount(total = 3, open = 2),
            today.minusDays(1).toEpochDay() to DayTaskCount(total = 2, open = 0),
            today.minusDays(4).toEpochDay() to DayTaskCount(total = 1, open = 1),
            today.plusDays(1).toEpochDay() to DayTaskCount(total = 2, open = 1),
            today.plusDays(3).toEpochDay() to DayTaskCount(total = 1, open = 0),
            today.plusDays(6).toEpochDay() to DayTaskCount(total = 3, open = 3),
            today.minusDays(8).toEpochDay() to DayTaskCount(total = 2, open = 1),
            today.plusDays(10).toEpochDay() to DayTaskCount(total = 1, open = 1),
        )
        val project = ProjectEntity(
            id = 1,
            title = "ریاضی",
            colorArgb = 0xFF58A6FF,
            icon = "calculate",
            progressStyle = ProgressStyle.CIRCLE,
            createdAt = now,
            updatedAt = now,
        )
        val tasks = listOf(
            TaskEntity(
                id = 1,
                title = "مطالعه مشتق",
                dueDateEpochDay = today.toEpochDay(),
                priority = Priority.HIGH,
                isCompleted = true,
                completedAtMillis = now,
                projectId = 1,
                createdAt = now,
                updatedAt = now,
            ),
            TaskEntity(
                id = 2,
                title = "حل تمرین انتگرال",
                dueDateEpochDay = today.toEpochDay(),
                priority = Priority.URGENT,
                projectId = 1,
                createdAt = now,
                updatedAt = now,
            ),
            TaskEntity(
                id = 3,
                title = "مرور فرمول‌ها",
                dueDateEpochDay = today.toEpochDay(),
                priority = Priority.MEDIUM,
                createdAt = now,
                updatedAt = now,
            ),
        )
        return CalendarUiState(
            year = year,
            month = month,
            monthTitle = jalaliMonthTitle(year, month),
            weeks = buildMonthWeeks(year, month, today, counts),
            selectedDate = today,
            selectedTitle = today.toPersianDayTitle(),
            selectedTasks = tasks,
            projects = listOf(project),
            today = today,
        )
    }
}
