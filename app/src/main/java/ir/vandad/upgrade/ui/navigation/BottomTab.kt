package ir.vandad.upgrade.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import ir.vandad.upgrade.R

/** Bottom navigation tabs. Order is right-to-left because the app is RTL. */
enum class BottomTab(
    val route: String,
    @StringRes val titleRes: Int,
    val icon: ImageVector,
) {
    Dashboard("dashboard", R.string.tab_dashboard, Icons.Rounded.Dashboard),
    Calendar("calendar", R.string.tab_calendar, Icons.Rounded.CalendarMonth),
    Notes("notes", R.string.tab_notes, Icons.Rounded.EditNote),
    Tasks("tasks", R.string.tab_tasks, Icons.Rounded.Checklist),
    Settings("settings", R.string.tab_settings, Icons.Rounded.Settings),
}
