package ir.vandad.upgrade.ui.project

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.local.entity.StageEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.Priority
import ir.vandad.upgrade.data.model.ProgressStyle
import ir.vandad.upgrade.domain.ProjectProgress
import ir.vandad.upgrade.domain.StageProgress
import ir.vandad.upgrade.ui.theme.UpgradeTheme
import ir.vandad.upgrade.util.toJalali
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
 * Renders the project detail screen with sample data on the JVM (Robolectric)
 * and writes screenshots/project_detail.png. Not part of the app.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ProjectDetailScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val now = 1_766_500_000_000L
    private val today = LocalDate.of(2026, 12, 24)
    private val projectColor = 0xFF58A6FF

    @Test
    fun projectDetailWithSampleData() {
        composeRule.setContent {
            UpgradeTheme {
                ProjectDetailScreen(
                    state = sampleState(),
                    onBack = { },
                    onToggleTask = { _, _ -> },
                    onDeleteTask = { },
                    onRestoreTask = { },
                    onAddTask = { _, _, _, _ -> },
                    onAddStage = { },
                    onEditStage = { _, _ -> },
                    onDeleteStage = { },
                    onMoveStage = { _, _ -> },
                    onEditProject = { _, _, _, _, _ -> },
                    onConfirmDeleteProject = { },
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
        val file = File(dir, "project_detail.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        assertTrue("Screenshot is empty: $file", file.length() > 0 && bitmap.width > 0)
    }

    private fun sampleState(): ProjectDetailUiState {
        val project = ProjectEntity(
            id = 1,
            title = "ریاضی",
            description = "درس ریاضی ترم",
            colorArgb = projectColor,
            icon = "calculate",
            progressStyle = ProgressStyle.CIRCLE,
            createdAt = now,
            updatedAt = now,
        )
        val stageOne = StageEntity(
            id = 10,
            projectId = 1,
            title = "فصل اول",
            sortOrder = 0,
            createdAt = now,
            updatedAt = now,
        )
        val stageTwo = StageEntity(
            id = 11,
            projectId = 1,
            title = "فصل دوم",
            sortOrder = 1,
            createdAt = now,
            updatedAt = now,
        )
        val tasksStageOne = listOf(
            task(101, "مطالعه مشتق", done = true, priority = Priority.MEDIUM, dayOffset = 0),
            task(102, "حل تمرین مشتق", done = false, priority = Priority.HIGH, dayOffset = 1),
        )
        val tasksStageTwo = listOf(
            task(103, "مطالعه انتگرال", done = true, priority = Priority.HIGH, dayOffset = 2),
            task(104, "حل تمرین انتگرال", done = false, priority = Priority.URGENT, dayOffset = -1),
        )
        val unstaged = listOf(
            task(105, "مرور فرمول‌ها", done = true, priority = Priority.LOW, dayOffset = null),
        )

        val stageProgressOne = StageProgress(stageOne.id, stageOne.title, totalTasks = 2, completedTasks = 1)
        val stageProgressTwo = StageProgress(stageTwo.id, stageTwo.title, totalTasks = 2, completedTasks = 1)

        return ProjectDetailUiState(
            isLoading = false,
            project = project,
            progress = ProjectProgress(
                projectId = 1,
                totalTasks = 5,
                completedTasks = 3,
                stages = listOf(stageProgressOne, stageProgressTwo),
            ),
            stages = listOf(
                StageWithTasks(stageOne, stageProgressOne, tasksStageOne),
                StageWithTasks(stageTwo, stageProgressTwo, tasksStageTwo),
            ),
            unstagedTasks = unstaged,
            today = today,
        )
    }

    private fun task(id: Long, title: String, done: Boolean, priority: Priority, dayOffset: Int?) = TaskEntity(
        id = id,
        title = title,
        dueDateEpochDay = dayOffset?.let { today.plusDays(it.toLong()).toEpochDay() },
        priority = priority,
        isCompleted = done,
        completedAtMillis = if (done) now else null,
        projectId = 1,
        createdAt = now,
        updatedAt = now,
    )
}
