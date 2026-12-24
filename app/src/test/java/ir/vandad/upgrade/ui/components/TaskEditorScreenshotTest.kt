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
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.local.entity.StageEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.Priority
import ir.vandad.upgrade.data.model.ProgressStyle
import ir.vandad.upgrade.data.model.RecurrenceType
import ir.vandad.upgrade.data.model.TaskRecurrence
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
import java.time.ZoneId

/**
 * Renders the shared task form card (edit mode) with sample data on the JVM
 * (Robolectric) and writes screenshots/task_form.jpg. Not part of the app.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h1080dp-xxhdpi")
class TaskEditorScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val now = 1_766_500_000_000L
    private val today = LocalDate.of(2026, 12, 24) // پنجشنبه ۳ دی ۱۴۰۵

    @Test
    fun taskEditorFormWithSampleData() {
        val project = ProjectEntity(
            id = 1,
            title = "ریاضی",
            colorArgb = 0xFF58A6FF,
            icon = "calculate",
            progressStyle = ProgressStyle.CIRCLE,
            createdAt = now,
            updatedAt = now,
        )
        val otherProject = ProjectEntity(
            id = 2,
            title = "زبان انگلیسی",
            colorArgb = 0xFF3FB950,
            icon = "translate",
            progressStyle = ProgressStyle.LINEAR,
            createdAt = now,
            updatedAt = now,
        )
        val stages = listOf(
            StageEntity(id = 10, projectId = 1, title = "فصل اول", sortOrder = 0, createdAt = now, updatedAt = now),
            StageEntity(id = 11, projectId = 1, title = "فصل دوم", sortOrder = 1, createdAt = now, updatedAt = now),
        )
        val task = TaskEntity(
            id = 5,
            title = "حل تمرین انتگرال",
            description = "تمرین‌های فصل دوم",
            dueDateEpochDay = today.toEpochDay(),
            priority = Priority.HIGH,
            projectId = 1,
            stageId = 11,
            reportRequired = true,
            reminderAtMillis = today.atTime(9, 30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            recurrence = TaskRecurrence(
                type = RecurrenceType.WEEKLY_DAYS,
                weekdaysMask = weekdaysToMask(setOf(DayOfWeek.SATURDAY, DayOfWeek.MONDAY)),
            ),
            createdAt = now,
            updatedAt = now,
        )

        composeRule.setContent {
            UpgradeTheme {
                val state = rememberTaskEditorState(initial = task, today = today)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(UpgradeColors.Background)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    TaskEditorCard(
                        state = state,
                        projects = listOf(project, otherProject),
                        stages = stages,
                        today = today,
                        onDismiss = { },
                        onSave = { },
                        onDelete = { },
                        modifier = Modifier.width(380.dp),
                        maxFieldsHeight = 880.dp,
                    )
                }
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
        // Small JPEG so the screenshot stays light in the repository.
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * 0.72).toInt(),
            (bitmap.height * 0.72).toInt(),
            true,
        )

        val dir = File(System.getProperty("screenshot.dir") ?: "screenshots").apply { mkdirs() }
        val file = File(dir, "task_form.jpg")
        FileOutputStream(file).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 55, out)
        }
        assertTrue("Screenshot is empty: $file", file.length() > 0 && bitmap.width > 0)
    }
}
