package ir.vandad.upgrade

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ir.vandad.upgrade.reminder.ReminderNotifier
import ir.vandad.upgrade.ui.UpgradeApp
import ir.vandad.upgrade.ui.theme.UpgradeTheme
import ir.vandad.upgrade.widget.WidgetUpdater
import java.time.LocalDate

class MainActivity : ComponentActivity() {

    /** Day page to open when the activity is started from a reminder notification or the widget. */
    private var openDayEpochDay by mutableStateOf<Long?>(null)

    /** True when the day page must open the new task form right away (widget add button). */
    private var openAddTask by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        readOpenIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            UpgradeTheme {
                UpgradeApp(
                    openDayEpochDay = openDayEpochDay,
                    openAddTask = openAddTask,
                    onOpenDayConsumed = {
                        openDayEpochDay = null
                        openAddTask = false
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readOpenIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        // The widget is also refreshed whenever the user comes back to the app.
        WidgetUpdater.refresh(this)
    }

    private fun readOpenIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            ReminderNotifier.ACTION_OPEN_TASK -> {
                val epochDay = intent.getLongExtra(ReminderNotifier.EXTRA_EPOCH_DAY, -1L)
                if (epochDay >= 0L) {
                    openDayEpochDay = epochDay
                    openAddTask = false
                }
            }

            WidgetUpdater.ACTION_OPEN_DAY, WidgetUpdater.ACTION_ADD_TASK -> {
                val epochDay = intent.getLongExtra(WidgetUpdater.EXTRA_EPOCH_DAY, -1L)
                openDayEpochDay = if (epochDay >= 0L) epochDay else LocalDate.now().toEpochDay()
                openAddTask = intent.action == WidgetUpdater.ACTION_ADD_TASK
            }
        }
    }
}
