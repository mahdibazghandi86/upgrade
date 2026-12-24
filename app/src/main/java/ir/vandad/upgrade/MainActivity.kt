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

class MainActivity : ComponentActivity() {

    /** Day page to open when the activity is started from a reminder notification. */
    private var openDayEpochDay by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openDayEpochDay = intent.dayFromNotification()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            UpgradeTheme {
                UpgradeApp(
                    openDayEpochDay = openDayEpochDay,
                    onOpenDayConsumed = { openDayEpochDay = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openDayEpochDay = intent.dayFromNotification()
    }

    private fun Intent.dayFromNotification(): Long? {
        if (action != ReminderNotifier.ACTION_OPEN_TASK) return null
        val epochDay = getLongExtra(ReminderNotifier.EXTRA_EPOCH_DAY, -1L)
        return epochDay.takeIf { it >= 0L }
    }
}
