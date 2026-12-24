package ir.vandad.upgrade.ui.dashboard

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import java.time.LocalDate

/**
 * Renders the activity grid with its new visible empty cells on the JVM
 * (Robolectric) and writes screenshots/grid.jpg. Not part of the app.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ActivityGridScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 12, 24)

    @Test
    fun activityGridWithVisibleEmptyCells() {
        val counts = mutableMapOf<Long, Int>()
        for (daysAgo in 0..370) {
            val date = today.minusDays(daysAgo.toLong())
            val seed = (date.toEpochDay() * 7 + 3).mod(11)
            counts[date.toEpochDay()] = if (seed < 4) 0 else seed - 3
        }
        val grid = buildActivityGrid(today, counts)

        composeRule.setContent {
            UpgradeTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1C2128))
                        .padding(16.dp),
                ) {
                    GridPreviewCard(grid)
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
        val cropHeight = minOf(bitmap.height, 720)
        val cropped = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, cropHeight)
        val scaled = Bitmap.createScaledBitmap(
            cropped,
            (cropped.width * 0.72).toInt(),
            (cropped.height * 0.72).toInt(),
            true,
        )
        val dir = File(System.getProperty("screenshot.dir") ?: "screenshots").apply { mkdirs() }
        val file = File(dir, "grid.jpg")
        FileOutputStream(file).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 55, out)
        }
        assertTrue("Screenshot is empty: $file", file.length() > 0 && bitmap.width > 0)
    }
}

@Composable
private fun GridPreviewCard(grid: ActivityGrid) {
    DashboardCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "فعالیت",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = UpgradeColors.Text,
            )
            Text(
                text = "یک سال گذشته",
                style = MaterialTheme.typography.labelSmall,
                color = UpgradeColors.TextMuted,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
            )
            ActivityGrid(
                grid = grid,
                selectedEpochDay = null,
                onDayClick = { },
            )
            ActivityLegend(modifier = Modifier.padding(top = 10.dp))
        }
    }
}
