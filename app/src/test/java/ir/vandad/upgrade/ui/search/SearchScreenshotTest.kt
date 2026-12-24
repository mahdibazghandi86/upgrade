package ir.vandad.upgrade.ui.search

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.Priority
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
 * Renders the search screen with sample results on the JVM (Robolectric)
 * and writes screenshots/search.jpg. Not part of the app.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class SearchScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 12, 24) // پنجشنبه ۳ دی ۱۴۰۵

    @Test
    fun searchWithSampleResults() {
        val tasks = listOf(
            TaskSearchItem(
                task = TaskEntity(
                    id = 1,
                    title = "مطالعه مشتق",
                    description = "مرور فصل اول",
                    dueDateEpochDay = today.toEpochDay(),
                    priority = Priority.HIGH,
                    isCompleted = false,
                    projectId = 1,
                    createdAt = 0,
                    updatedAt = 0,
                ),
                projectTitle = "ریاضی",
            ),
            TaskSearchItem(
                task = TaskEntity(
                    id = 2,
                    title = "حل تمرین‌های مشتق",
                    dueDateEpochDay = today.minusDays(1).toEpochDay(),
                    priority = Priority.MEDIUM,
                    isCompleted = true,
                    projectId = 1,
                    createdAt = 0,
                    updatedAt = 0,
                ),
                projectTitle = "ریاضی",
            ),
        )
        val notes = listOf(
            NoteSearchItem(
                epochDay = today.toEpochDay(),
                date = today,
                dateTitle = "پنجشنبه ۳ دی ۱۴۰۵",
                snippet = "# مرور فصل اول، امروز مشتق و انتگرال خواندم",
                highlightQuery = "مشتق",
            ),
            NoteSearchItem(
                epochDay = today.minusDays(2).toEpochDay(),
                date = today.minusDays(2),
                dateTitle = "سه‌شنبه ۱ دی ۱۴۰۵",
                snippet = "اتچ: جزوه مشتق.pdf",
                highlightQuery = "مشتق",
            ),
        )
        val state = SearchUiState(
            query = "مشتق",
            appliedQuery = "مشتق",
            filter = SearchFilter.ALL,
            tasks = tasks,
            notes = notes,
            today = today,
        )

        composeRule.setContent {
            UpgradeTheme {
                SearchScreen(
                    state = state,
                    onBack = { },
                    onQueryChange = { },
                    onFilterChange = { },
                    onOpenOnlyToggle = { },
                    onOpenNote = { },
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
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * 0.72).toInt(),
            (bitmap.height * 0.72).toInt(),
            true,
        )

        val dir = File(System.getProperty("screenshot.dir") ?: "screenshots").apply { mkdirs() }
        val file = File(dir, "search.jpg")
        FileOutputStream(file).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 55, out)
        }
        assertTrue("Screenshot is empty: $file", file.length() > 0 && bitmap.width > 0)
    }
}
