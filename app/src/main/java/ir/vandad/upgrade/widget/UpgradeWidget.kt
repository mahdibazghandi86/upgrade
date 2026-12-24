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

/** 4x2 home screen widget with today's open tasks. */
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

/** The widget UI: header, Jalali date, up to 5 tasks of today and an add button. */
@Composable
fun UpgradeWidgetContent(snapshot: WidgetSnapshot) {
    val context = LocalContext.current
    val today = java.time.LocalDate.now().toEpochDay()

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(UpgradeColors.Background))
            .cornerRadius(16.dp)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                provider = ImageProvider(R.drawable.widget_app_icon),
                contentDescription = null,
                modifier = GlanceModifier.size(18.dp),
            )
            Spacer(GlanceModifier.width(6.dp))
            Text(
                text = "Upgrade",
                style = TextStyle(
                    color = ColorProvider(UpgradeColors.Text),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(GlanceModifier.defaultWeight())
            Text(
                text = snapshot.dateTitle,
                style = TextStyle(
                    color = ColorProvider(UpgradeColors.TextMuted),
                    fontSize = 11.sp,
                ),
                modifier = GlanceModifier.semantics { testTag = "widget_date" },
            )
        }

        Spacer(GlanceModifier.height(2.dp))
        Text(
            text = "تسک‌های امروز",
            style = TextStyle(
                color = ColorProvider(UpgradeColors.TextMuted),
                fontSize = 11.sp,
            ),
        )
        Spacer(GlanceModifier.height(6.dp))

        if (snapshot.tasks.isEmpty()) {
            Text(
                text = "امروز تسکی نداری",
                style = TextStyle(
                    color = ColorProvider(UpgradeColors.TextMuted),
                    fontSize = 12.sp,
                ),
                modifier = GlanceModifier.semantics { testTag = "widget_empty" },
            )
        } else {
            snapshot.tasks.forEach { task ->
                WidgetTaskRow(task = task, todayEpochDay = today)
            }
        }

        Spacer(GlanceModifier.defaultWeight())

        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .cornerRadius(10.dp)
                .background(ColorProvider(UpgradeColors.Surface))
                .clickable(actionStartActivity(widgetIntent(context, WidgetUpdater.ACTION_ADD_TASK, today)))
                .semantics { testTag = "widget_add_task" },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "+ افزودن تسک",
                style = TextStyle(
                    color = ColorProvider(UpgradeColors.Blue),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
                modifier = GlanceModifier.padding(vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun WidgetTaskRow(task: WidgetTask, todayEpochDay: Long) {
    val context = LocalContext.current
    val dotColor = widgetPriorityColor(task.priority)
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .cornerRadius(8.dp)
            .clickable(actionStartActivity(widgetIntent(context, WidgetUpdater.ACTION_OPEN_DAY, todayEpochDay)))
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier
                .size(8.dp)
                .cornerRadius(4.dp)
                .background(ColorProvider(dotColor)),
        ) {}
        Spacer(GlanceModifier.width(6.dp))
        Text(
            text = task.title,
            style = TextStyle(
                color = ColorProvider(UpgradeColors.Text),
                fontSize = 12.sp,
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
