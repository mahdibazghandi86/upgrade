package ir.vandad.upgrade.ui.dashboard

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.model.ProgressStyle
import ir.vandad.upgrade.domain.ProjectProgress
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
import java.time.LocalDate

/**
 * Renders the dashboard with sample data on the JVM (Robolectric native graphics)
 * and writes screenshots/dashboard.png. Not part of the app.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class DashboardScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val now = 1_766_500_000_000L
    private val today = LocalDate.of(2026, 12, 24)

    @Test
    fun dashboardWithSampleData() {
        composeRule.setContent {
            UpgradeTheme {
                DashboardScreen(
                    state = sampleState(),
                    onAddProject = { _, _, _, _ -> },
                    onEditProject = { _, _, _, _, _ -> },
                    onArchiveToggle = { _, _ -> },
                    onDeleteProject = { },
                    onOpenCalendar = { },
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
        val file = File(dir, "dashboard.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        assertTrue("Screenshot is empty: $file", file.length() > 0 && bitmap.width > 0)
    }

    private fun sampleState(): DashboardUiState {
        val math = ProjectEntity(
            id = 1,
            title = "ریاضی",
            description = "درس ریاضی ترم",
            colorArgb = 0xFF58A6FF,
            icon = "calculate",
            progressStyle = ProgressStyle.CIRCLE,
            createdAt = now,
            updatedAt = now,
        )
        val android = ProjectEntity(
            id = 2,
            title = "برنامه‌نویسی اندروید",
            description = "پروژه Kotlin و Compose",
            colorArgb = 0xFF3FB950,
            icon = "code",
            progressStyle = ProgressStyle.LINEAR,
            sortOrder = 1,
            createdAt = now,
            updatedAt = now,
        )
        val english = ProjectEntity(
            id = 3,
            title = "زبان انگلیسی",
            description = "ترم گذشته",
            colorArgb = 0xFFBC8CFF,
            icon = "translate",
            isArchived = true,
            sortOrder = 2,
            progressStyle = ProgressStyle.CIRCLE,
            createdAt = now,
            updatedAt = now,
        )
        return DashboardUiState(
            isLoading = false,
            activeProjects = listOf(
                ProjectCardUi(math, ProjectProgress(1, totalTasks = 5, completedTasks = 3, stages = emptyList())),
                ProjectCardUi(android, ProjectProgress(2, totalTasks = 8, completedTasks = 5, stages = emptyList())),
            ),
            archivedProjects = listOf(
                ProjectCardUi(english, ProjectProgress(3, totalTasks = 4, completedTasks = 4, stages = emptyList())),
            ),
            today = TodaySummary(total = 5, completed = 2, overdue = 1),
            activityByDay = sampleActivity(),
            defaultProgressStyle = ProgressStyle.CIRCLE,
            todayDate = today,
        )
    }

    /** Deterministic activity for the last year with values from 0 to 7. */
    private fun sampleActivity(): Map<Long, Int> {
        val result = mutableMapOf<Long, Int>()
        for (daysAgo in 0..370) {
            val date = today.minusDays(daysAgo.toLong())
            val seed = (date.toEpochDay() * 7 + 3).mod(11)
            val count = if (seed < 4) 0 else seed - 3
            result[date.toEpochDay()] = count
        }
        return result
    }
}
