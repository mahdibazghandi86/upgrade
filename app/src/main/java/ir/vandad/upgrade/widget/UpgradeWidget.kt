package ir.vandad.upgrade.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.semantics
import androidx.glance.semantics.testTag
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import ir.vandad.upgrade.MainActivity
import ir.vandad.upgrade.R
import ir.vandad.upgrade.ui.theme.UpgradeColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Home screen widget with today's open tasks, resizable from 2x1 to 4x4. */
class UpgradeWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) { loadWidgetSnapshot(context) }
        provideContent {
            UpgradeWidgetContent(snapshot)
        }
    }
}

/** Connects the widget to Android and reschedules updates when it is added. */
class UpgradeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UpgradeWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdater.refresh(context)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetScheduler.schedule(context)
    }
}

/**
 * The widget UI:
 * - normal sizes: header with the new trend icon, app name, Jalali date below it,
 *   a thin divider, one row per task (priority dot + title) and a full-width blue
 *   add button,
 * - compact sizes (2x1): one header row with date and a round add button, plus at
 *   most one task line, so nothing is clipped.
 */
@Composable
fun UpgradeWidgetContent(snapshot: WidgetSnapshot) {
    val today = java.time.LocalDate.now().toEpochDay()
    val size = LocalSize.current
    // LocalSize is zero in unit tests, where the normal layout is used.
    val height = size.height
    val compact = height > 0.dp && height < 140.dp

    if (compact) {
        CompactWidgetContent(snapshot = snapshot, today = today, height = height)
    } else {
        NormalWidgetContent(snapshot = snapshot, today = today, height = height)
    }
}

@Composable
private fun NormalWidgetContent(snapshot: WidgetSnapshot, today: Long, height: androidx.compose.ui.unit.Dp) {
    val context = LocalContext.current
    // Each task row needs about 28dp including its 10dp gap, plus a fixed
    // header, divider, add button and 16dp padding (about 127dp). The limits
    // below keep the content inside the card at every resize step.
    val maxTasks = when {
        height <= 0.dp -> 4
        height >= 310.dp -> 5
        height >= 250.dp -> 4
        height >= 205.dp -> 3
        height >= 175.dp -> 2
        height >= 145.dp -> 1
        else -> 0
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(UpgradeColors.Surface))
            .cornerRadius(24.dp)
            .padding(16.dp),
    ) {
        // Header: app icon and title, with the Jalali date below in a dimmer color.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                provider = ImageProvider(R.drawable.widget_app_icon),
                contentDescription = null,
                modifier = GlanceModifier.size(26.dp),
            )
            Spacer(GlanceModifier.width(10.dp))
            Column {
                Text(
                    text = "Upgrade",
                    style = TextStyle(
                        color = ColorProvider(UpgradeColors.Text),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Text(
                    text = snapshot.dateTitle,
                    style = TextStyle(
                        color = ColorProvider(UpgradeColors.TextMuted),
                        fontSize = 12.sp,
                    ),
                    modifier = GlanceModifier.semantics { testTag = "widget_date" },
                )
            }
        }

        Spacer(GlanceModifier.height(10.dp))
        // Thin divider under the title.
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(1.dp)
                .background(ColorProvider(UpgradeColors.Border)),
        ) {}
        Spacer(GlanceModifier.height(10.dp))

        if (snapshot.tasks.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "امروز تسکی نداری",
                    style = TextStyle(
                        color = ColorProvider(UpgradeColors.TextMuted),
                        fontSize = 13.sp,
                    ),
                    modifier = GlanceModifier.semantics { testTag = "widget_empty" },
                )
            }
        } else {
            Column(modifier = GlanceModifier.fillMaxWidth()) {
                snapshot.tasks.take(maxTasks).forEachIndexed { index, task ->
                    if (index > 0) Spacer(GlanceModifier.height(10.dp))
                    WidgetTaskRow(task = task, todayEpochDay = today)
                }
            }
            Spacer(GlanceModifier.defaultWeight())
        }

        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .cornerRadius(12.dp)
                .background(ColorProvider(UpgradeColors.Blue))
                .clickable(actionStartActivity(widgetIntent(context, WidgetUpdater.ACTION_ADD_TASK, today)))
                .semantics { testTag = "widget_add_task" },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "+ افزودن تسک",
                style = TextStyle(
                    color = ColorProvider(UpgradeColors.Background),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
                modifier = GlanceModifier.padding(vertical = 9.dp),
            )
        }
    }
}

/** Small layout for 2x1 and other short sizes: header row, at most one task, no clipping. */
@Composable
private fun CompactWidgetContent(snapshot: WidgetSnapshot, today: Long, height: androidx.compose.ui.unit.Dp) {
    val context = LocalContext.current
    val maxTasks = if (height >= 82.dp) 1 else 0

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(UpgradeColors.Surface))
            .cornerRadius(24.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                provider = ImageProvider(R.drawable.widget_app_icon),
                contentDescription = null,
                modifier = GlanceModifier.size(20.dp),
            )
            Spacer(GlanceModifier.width(6.dp))
            Text(
                text = "Upgrade",
                style = TextStyle(
                    color = ColorProvider(UpgradeColors.Text),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            Spacer(GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier
                    .size(26.dp)
                    .cornerRadius(8.dp)
                    .background(ColorProvider(UpgradeColors.Blue))
                    .clickable(actionStartActivity(widgetIntent(context, WidgetUpdater.ACTION_ADD_TASK, today)))
                    .semantics { testTag = "widget_add_task" },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+",
                    style = TextStyle(
                        color = ColorProvider(UpgradeColors.Background),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
        Spacer(GlanceModifier.height(2.dp))
        Text(
            text = snapshot.dateTitle,
            style = TextStyle(
                color = ColorProvider(UpgradeColors.TextMuted),
                fontSize = 11.sp,
            ),
            maxLines = 1,
            modifier = GlanceModifier.semantics { testTag = "widget_date" },
        )

        if (maxTasks > 0) {
            Spacer(GlanceModifier.height(2.dp))
            val first = snapshot.tasks.firstOrNull()
            if (first == null) {
                Text(
                    text = "امروز تسکی نداری",
                    style = TextStyle(
                        color = ColorProvider(UpgradeColors.TextMuted),
                        fontSize = 11.sp,
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.semantics { testTag = "widget_empty" },
                )
            } else {
                WidgetTaskRow(task = first, todayEpochDay = today, fontSize = 12.sp, dotSize = 6.dp)
            }
        }
    }
}

@Composable
private fun WidgetTaskRow(
    task: WidgetTask,
    todayEpochDay: Long,
    fontSize: androidx.compose.ui.unit.TextUnit = 14.sp,
    dotSize: androidx.compose.ui.unit.Dp = 8.dp,
) {
    val context = LocalContext.current
    val dotColor = widgetPriorityColor(task.priority)
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .cornerRadius(8.dp)
            .clickable(actionStartActivity(widgetIntent(context, WidgetUpdater.ACTION_OPEN_DAY, todayEpochDay))),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier
                .size(dotSize)
                .cornerRadius(dotSize / 2)
                .background(ColorProvider(dotColor)),
        ) {}
        Spacer(GlanceModifier.width(10.dp))
        Text(
            text = task.title,
            style = TextStyle(
                color = ColorProvider(UpgradeColors.Text),
                fontSize = fontSize,
            ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight(),
        )
    }
}

/** Intent that opens the app on today's day page (or directly on the new task form). */
fun widgetIntent(context: Context, action: String, epochDay: Long): Intent =
    Intent(context, MainActivity::class.java).apply {
        this.action = action
        putExtra(WidgetUpdater.EXTRA_EPOCH_DAY, epochDay)
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
