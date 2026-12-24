package ir.vandad.upgrade.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Image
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.vandad.upgrade.R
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
 * Draws previews of the new widget look with Jetpack Compose on the JVM
 * (Robolectric) and writes screenshots/widget.jpg (4x2) and
 * screenshots/widget_sizes.jpg (2x1, 4x2 and 4x4). Glance testing does not
 * render pixels, so these previews mirror UpgradeWidgetContent with the same
 * texts, colors and layout. Not part of the app.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class WidgetPreviewScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val tasks = listOf(
        WidgetTask(1, "حل تمرین انتگرال", Priority.URGENT),
        WidgetTask(2, "مطالعه مشتق", Priority.HIGH),
        WidgetTask(3, "مرور فرمول‌های حد", Priority.MEDIUM),
        WidgetTask(4, "خواندن جزوه فصل دوم", Priority.LOW),
    )
    private val snapshot = WidgetSnapshot("پنجشنبه ۳ دی ۱۴۰۵", tasks)

    @Test
    fun widgetPreview() {
        composeRule.setContent {
            UpgradeTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1C2128))
                        .padding(20.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    WidgetPreviewFull(snapshot = snapshot, height = 220.dp)
                }
            }
        }
        composeRule.waitForIdle()
        capture("widget.jpg", cropHeight = 880)
    }

    @Test
    fun widgetSizePreviews() {
        composeRule.setContent {
            UpgradeTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1C2128))
                        .padding(16.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            WidgetPreviewCompact(snapshot = snapshot, width = 156.dp, height = 62.dp)
                            WidgetPreviewCompact(
                                snapshot = WidgetSnapshot("پنجشنبه ۳ دی ۱۴۰۵", emptyList()),
                                width = 156.dp,
                                height = 62.dp,
                            )
                        }
                        Text(
                            text = "4×2",
                            style = MaterialTheme.typography.labelSmall,
                            color = UpgradeColors.TextMuted,
                        )
                        WidgetPreviewFull(snapshot = snapshot, height = 220.dp)
                        Text(
                            text = "4×4",
                            style = MaterialTheme.typography.labelSmall,
                            color = UpgradeColors.TextMuted,
                        )
                        WidgetPreviewFull(
                            snapshot = WidgetSnapshot(
                                "پنجشنبه ۳ دی ۱۴۰۵",
                                tasks + WidgetTask(5, "تمرین فصل سوم", Priority.MEDIUM),
                            ),
                            height = 320.dp,
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        capture("widget_sizes.jpg", cropHeight = 2900)
    }

    private fun capture(name: String, cropHeight: Int) {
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
        val cropped = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, minOf(bitmap.height, cropHeight))
        val scaled = Bitmap.createScaledBitmap(
            cropped,
            (cropped.width * 0.72).toInt(),
            (cropped.height * 0.72).toInt(),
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

@Composable
private fun WidgetPreviewFull(snapshot: WidgetSnapshot, height: Dp) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(24.dp),
        color = UpgradeColors.Surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, UpgradeColors.Border),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.widget_app_icon),
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Upgrade",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = UpgradeColors.Text,
                    )
                    Text(
                        text = snapshot.dateTitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        color = UpgradeColors.TextMuted,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(UpgradeColors.Border),
            )
            Spacer(Modifier.height(10.dp))
            val maxTasks = when {
                height >= 310.dp -> 5
                height >= 250.dp -> 4
                height >= 205.dp -> 3
                height >= 175.dp -> 2
                height >= 145.dp -> 1
                else -> 0
            }
            if (snapshot.tasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "امروز تسکی نداری",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = UpgradeColors.TextMuted,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    snapshot.tasks.take(maxTasks).forEach { task ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(widgetPriorityColor(task.priority)),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = UpgradeColors.Text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = UpgradeColors.Blue,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "+ افزودن تسک",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = UpgradeColors.Background,
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetPreviewCompact(snapshot: WidgetSnapshot, width: Dp, height: Dp) {
    Surface(
        modifier = Modifier
            .width(width)
            .height(height),
        shape = RoundedCornerShape(24.dp),
        color = UpgradeColors.Surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, UpgradeColors.Border),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(R.drawable.widget_app_icon),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Upgrade",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = UpgradeColors.Text,
                    maxLines = 1,
                )
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(UpgradeColors.Blue),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = UpgradeColors.Background,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = snapshot.dateTitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = UpgradeColors.TextMuted,
                maxLines = 1,
            )
            if (height >= 82.dp) {
                Spacer(Modifier.height(2.dp))
                val first = snapshot.tasks.firstOrNull()
                if (first == null) {
                    Text(
                        text = "امروز تسکی نداری",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = UpgradeColors.TextMuted,
                        maxLines = 1,
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(widgetPriorityColor(first.priority)),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = first.title,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                            color = UpgradeColors.Text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
