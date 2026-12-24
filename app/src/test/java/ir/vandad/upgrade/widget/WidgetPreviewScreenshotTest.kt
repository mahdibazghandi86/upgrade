package ir.vandad.upgrade.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import ir.vandad.upgrade.data.model.Priority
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

/**
 * Draws a preview of the widget look with Jetpack Compose on the JVM
 * (Robolectric) and writes screenshots/widget.jpg. Glance testing does not
 * render pixels, so this preview mirrors UpgradeWidgetContent with the same
 * texts, colors and layout. Not part of the app.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class WidgetPreviewScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun widgetPreview() {
        val tasks = listOf(
            WidgetTask(1, "حل تمرین انتگرال", Priority.URGENT),
            WidgetTask(2, "مطالعه مشتق", Priority.HIGH),
            WidgetTask(3, "مرور فرمول‌های حد", Priority.MEDIUM),
            WidgetTask(4, "خواندن جزوه فصل دوم", Priority.LOW),
        )
        composeRule.setContent {
            UpgradeTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1C2128))
                        .padding(20.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    WidgetPreviewCard(WidgetSnapshot("پنجشنبه ۳ دی ۱۴۰۵", tasks))
                }
            }
        }
        composeRule.waitForIdle()

        val view: View = composeRule.activity.window.decorView
        if (view.width == 0 || view.height == 0) {
            view.measure(
                View.MeasureSpec.makeMeasureSpec(1233, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(700, View.MeasureSpec.EXACTLY),
            )
            view.layout(0, 0, 1233, 700)
        }
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        // Crop to the top part where the widget card sits.
        val cropHeight = minOf(bitmap.height, 1080)
        val cropped = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, cropHeight)
        val scaled = Bitmap.createScaledBitmap(
            cropped,
            (cropped.width * 0.72).toInt(),
            (cropped.height * 0.72).toInt(),
            true,
        )

        val dir = File(System.getProperty("screenshot.dir") ?: "screenshots").apply { mkdirs() }
        val file = File(dir, "widget.jpg")
        FileOutputStream(file).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 55, out)
        }
        assertTrue("Screenshot is empty: $file", file.length() > 0 && bitmap.width > 0)
    }
}

@Composable
private fun WidgetPreviewCard(snapshot: WidgetSnapshot) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp),
        shape = RoundedCornerShape(16.dp),
        color = UpgradeColors.Background,
        border = BorderStroke(1.dp, UpgradeColors.Border),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = UpgradeColors.Blue,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Upgrade",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = UpgradeColors.Text,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = snapshot.dateTitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = UpgradeColors.TextMuted,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = "تسک‌های امروز",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = UpgradeColors.TextMuted,
            )
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                snapshot.tasks.forEach { task ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(widgetPriorityColor(task.priority)),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = UpgradeColors.Text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = UpgradeColors.Surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "+ افزودن تسک",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                        color = UpgradeColors.Blue,
                    )
                }
            }
        }
    }
}
