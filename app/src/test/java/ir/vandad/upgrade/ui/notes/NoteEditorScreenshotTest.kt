package ir.vandad.upgrade.ui.notes

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import ir.vandad.upgrade.data.local.entity.AttachmentEntity
import ir.vandad.upgrade.data.local.entity.DailyNoteEntity
import ir.vandad.upgrade.data.model.AttachmentType
import ir.vandad.upgrade.ui.theme.UpgradeTheme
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
import java.time.ZoneId

/**
 * Renders the note editor in preview and write mode with mixed Persian/English
 * sample text on the JVM (Robolectric) and writes screenshots/note_editor.jpg
 * and screenshots/note_editor_edit.jpg. Not part of the app.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h1000dp-xxhdpi")
class NoteEditorScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 12, 24) // پنجشنبه ۳ دی ۱۴۰۵
    private val now = today.atTime(9, 30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val markdown = """
        # مرور فصل اول

        امروز **مشتق** و *انتگرال* را مرور کردم و تمرین `صفحه ۴۲` را حل کردم.

        Review chapter one: limits and continuity در ۳۰ دقیقه.

        - مرور فرمول‌های مشتق
        - [x] حل تمرین ۱
        - [ ] حل تمرین ۲

        > نکته: حل تمرین‌ها مهم‌تر از خواندن است.

        1. اول تعریف
        2. بعد مثال

        ```kotlin
        fun f(x: Int) = x * x
        ```

        [جزوه کامل](https://example.com)
    """.trimIndent()

    private fun sampleState(): NoteEditorUiState {
        val filesDir = composeRule.activity.filesDir
        val imageFile = File(filesDir, "attachments/1/photo.png").apply { parentFile?.mkdirs() }
        val image = Bitmap.createBitmap(240, 160, Bitmap.Config.ARGB_8888)
        val imageCanvas = Canvas(image)
        imageCanvas.drawColor(Color.parseColor("#1F6FEB"))
        imageCanvas.drawRect(30f, 40f, 210f, 120f, android.graphics.Paint().apply { color = Color.parseColor("#58A6FF") })
        FileOutputStream(imageFile).use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }

        return NoteEditorUiState(
            date = today,
            title = today.toPersianDayTitle(),
            text = markdown,
            note = DailyNoteEntity(
                id = 1,
                dateEpochDay = today.toEpochDay(),
                contentMarkdown = markdown,
                createdAt = now,
                updatedAt = now,
            ),
            attachments = listOf(
                AttachmentEntity(
                    id = 1,
                    filePath = "attachments/1/photo.png",
                    type = AttachmentType.IMAGE,
                    name = "تخته‌نویسی کلاس.png",
                    sizeBytes = imageFile.length(),
                    mimeType = "image/png",
                    dailyNoteId = 1,
                    createdAt = now,
                    updatedAt = now,
                ),
                AttachmentEntity(
                    id = 2,
                    filePath = "attachments/1/jozve.pdf",
                    type = AttachmentType.FILE,
                    name = "جزوه فصل اول.pdf",
                    sizeBytes = 24_576,
                    mimeType = "application/pdf",
                    dailyNoteId = 1,
                    createdAt = now,
                    updatedAt = now,
                ),
            ),
            today = today,
            loaded = true,
        )
    }

    @Test
    fun noteEditorPreviewWithSampleData() {
        renderAndCapture(EditorMode.PREVIEW, "note_editor.jpg")
    }

    @Test
    fun noteEditorWriteWithSampleData() {
        renderAndCapture(EditorMode.WRITE, "note_editor_edit.jpg")
    }

    private fun renderAndCapture(mode: EditorMode, name: String) {
        val state = sampleState()
        composeRule.setContent {
            UpgradeTheme {
                NoteEditorScreen(
                    state = state,
                    onBack = { },
                    onTextChange = { },
                    onSave = { },
                    initialMode = mode,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(500)
        composeRule.waitForIdle()

        val view: View = composeRule.activity.window.decorView
        if (view.width == 0 || view.height == 0) {
            view.measure(
                View.MeasureSpec.makeMeasureSpec(1233, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(3000, View.MeasureSpec.EXACTLY),
            )
            view.layout(0, 0, 1233, 3000)
        }
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        // Smaller copy so the screenshot stays a small file.
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * 0.72).toInt(),
            (bitmap.height * 0.72).toInt(),
            true,
        )

        val dir = File(System.getProperty("screenshot.dir") ?: "screenshots").apply { mkdirs() }
        val file = File(dir, name)
        FileOutputStream(file).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 55, out)
        }
        assertTrue("Screenshot is empty: $file", file.length() > 0 && bitmap.width > 0)
    }
}
