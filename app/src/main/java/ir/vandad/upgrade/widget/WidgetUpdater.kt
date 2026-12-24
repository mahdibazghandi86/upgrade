package ir.vandad.upgrade.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/**
 * Single entry point that refreshes the home screen widget. Task changes in
 * TaskRepository, the app start, the boot receiver and the alarm receiver all
 * call this object, so the update code lives in one place.
 */
object WidgetUpdater {
    const val ACTION_OPEN_DAY = "ir.vandad.upgrade.action.WIDGET_OPEN_DAY"
    const val ACTION_ADD_TASK = "ir.vandad.upgrade.action.WIDGET_ADD_TASK"
    const val EXTRA_EPOCH_DAY = "ir.vandad.upgrade.extra.WIDGET_EPOCH_DAY"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Updates all placed widgets and keeps the backup alarms scheduled. */
    suspend fun updateAll(context: Context) {
        val appContext = context.applicationContext
        runCatching { UpgradeWidget().updateAll(appContext) }
        WidgetScheduler.schedule(appContext)
    }

    /** Fire-and-forget refresh for callers that are not coroutines. */
    fun refresh(context: Context) {
        val appContext = context.applicationContext
        scope.launch { updateAll(appContext) }
    }
}

/** Pins the widget to the home screen when the launcher supports it. */
object WidgetPin {
    fun isSupported(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported
    }

    fun requestPin(context: Context): Boolean {
        if (!isSupported(context)) return false
        val provider = ComponentName(context, UpgradeWidgetReceiver::class.java)
        return AppWidgetManager.getInstance(context).requestPinAppWidget(provider, null, null)
    }
}

/**
 * Backup update alarms for the widget: a repeating inexact alarm every 15
 * minutes and one alarm at the start of the next day, so a new day shows its
 * tasks without opening the app.
 */
object WidgetScheduler {
    const val ACTION_PERIODIC = "ir.vandad.upgrade.action.WIDGET_PERIODIC"
    const val ACTION_NEW_DAY = "ir.vandad.upgrade.action.WIDGET_NEW_DAY"

    const val PERIOD_MILLIS = 15 * 60 * 1000L
    private const val REQUEST_PERIODIC = 9_100
    private const val REQUEST_NEW_DAY = 9_101

    fun schedule(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        manager.setInexactRepeating(
            AlarmManager.RTC,
            nowMillis + PERIOD_MILLIS,
            PERIOD_MILLIS,
            pendingIntent(context, ACTION_PERIODIC, REQUEST_PERIODIC),
        )
        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            nextDayStartMillis(nowMillis, zone),
            pendingIntent(context, ACTION_NEW_DAY, REQUEST_NEW_DAY),
        )
    }

    /** Epoch millis of the first moment of the next local day. */
    fun nextDayStartMillis(
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val today = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        return nextDayStart(today, zone)
    }

    fun nextDayStart(today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Long =
        today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    private fun pendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, WidgetUpdateReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
