package ir.vandad.upgrade.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.vandad.upgrade.R
import ir.vandad.upgrade.UpgradeApplication
import ir.vandad.upgrade.data.model.ProgressStyle
import ir.vandad.upgrade.ui.reminders.ReminderPermissions
import ir.vandad.upgrade.ui.theme.UpgradeColors
import ir.vandad.upgrade.widget.WidgetPin

@Composable
fun SettingsRoute() {
    val context = LocalContext.current
    val app = context.applicationContext as UpgradeApplication
    val defaultStyle by app.settings.defaultProgressStyle.collectAsStateWithLifecycle()

    var notificationAllowed by remember { mutableStateOf(ReminderPermissions.notificationsAllowed(context)) }
    var exactAlarmAllowed by remember { mutableStateOf(ReminderPermissions.exactAlarmAllowed(context)) }

    // Refresh the permission state when the user comes back from the Android settings.
    LifecycleResumeEffect(Unit) {
        notificationAllowed = ReminderPermissions.notificationsAllowed(context)
        exactAlarmAllowed = ReminderPermissions.exactAlarmAllowed(context)
        onPauseOrDispose { }
    }

    SettingsScreen(
        defaultProgressStyle = defaultStyle,
        onDefaultProgressStyleChange = app.settings::setDefaultProgressStyle,
        notificationAllowed = notificationAllowed,
        exactAlarmAllowed = exactAlarmAllowed,
        onOpenNotificationSettings = { ReminderPermissions.openNotificationSettings(context) },
        onOpenExactAlarmSettings = { ReminderPermissions.openExactAlarmSettings(context) },
        onAddWidget = {
            val requested = WidgetPin.requestPin(context)
            if (!requested) {
                Toast.makeText(
                    context,
                    "افزودن ویجت در این لانچر پشتیبانی نمی‌شود. آن را از صفحه اصلی و بخش ویجت‌ها اضافه کن.",
                    Toast.LENGTH_LONG,
                ).show()
            }
        },
    )
}

@Composable
fun SettingsScreen(
    defaultProgressStyle: ProgressStyle,
    onDefaultProgressStyleChange: (ProgressStyle) -> Unit,
    modifier: Modifier = Modifier,
    notificationAllowed: Boolean = true,
    exactAlarmAllowed: Boolean = true,
    onOpenNotificationSettings: () -> Unit = {},
    onOpenExactAlarmSettings: () -> Unit = {},
    onAddWidget: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(UpgradeColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "نوار پیشرفت پیش‌فرض پروژه‌های جدید",
            style = MaterialTheme.typography.titleSmall,
            color = UpgradeColors.Text,
        )
        Text(
            text = "برای هر پروژه می‌توانی از منوی ویرایش، نوار پیشرفت را جداگانه هم عوض کنی.",
            style = MaterialTheme.typography.bodySmall,
            color = UpgradeColors.TextMuted,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StyleChoice(
                label = "دایره‌ای",
                selected = defaultProgressStyle == ProgressStyle.CIRCLE,
                onClick = { onDefaultProgressStyleChange(ProgressStyle.CIRCLE) },
            )
            StyleChoice(
                label = "خطی",
                selected = defaultProgressStyle == ProgressStyle.LINEAR,
                onClick = { onDefaultProgressStyleChange(ProgressStyle.LINEAR) },
            )
        }

        Spacer(Modifier.padding(top = 4.dp))

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = UpgradeColors.Surface,
            border = BorderStroke(1.dp, UpgradeColors.Border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "یادآوری‌ها",
                    style = MaterialTheme.typography.titleSmall,
                    color = UpgradeColors.Text,
                )
                Text(
                    text = "برای نمایش یادآوری‌ها در زمان تعیین‌شده، این دو اجازه باید داده شوند. اگر اجازه‌ای رد شده باشد، اپ کرش نمی‌کند و یادآوری ممکن است با تأخیر بیاید یا نمایش داده نشود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = UpgradeColors.TextMuted,
                )
                PermissionRow(
                    title = "نمایش نوتیفیکیشن (اندروید ۱۳ و جدیدتر)",
                    allowed = notificationAllowed,
                    onOpenSettings = onOpenNotificationSettings,
                )
                PermissionRow(
                    title = "آلارم دقیق (اندروید ۱۲ و جدیدتر)",
                    allowed = exactAlarmAllowed,
                    onOpenSettings = onOpenExactAlarmSettings,
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = UpgradeColors.Surface,
            border = BorderStroke(1.dp, UpgradeColors.Border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "ویجت",
                    style = MaterialTheme.typography.titleSmall,
                    color = UpgradeColors.Text,
                )
                Text(
                    text = "ویجت صفحه اصلی تسک‌های انجام‌نشدهٔ امروز را نشان می‌دهد و با یک لمس صفحهٔ امروز را باز می‌کند. اندازه‌اش از ۲×۱ تا ۴×۴ قابل تغییر است و بعد از هر تغییر تسک خودش تازه می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = UpgradeColors.TextMuted,
                )
                OutlinedButton(
                    onClick = onAddWidget,
                    border = BorderStroke(1.dp, UpgradeColors.Border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = UpgradeColors.Blue),
                ) {
                    Text("افزودن ویجت", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Text(
            text = stringResource(R.string.placeholder_hint),
            style = MaterialTheme.typography.bodySmall,
            color = UpgradeColors.TextMuted,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    allowed: Boolean,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = UpgradeColors.Text,
            )
            Text(
                text = if (allowed) "مجاز است" else "اجازه داده نشده",
                style = MaterialTheme.typography.labelSmall,
                color = if (allowed) UpgradeColors.Green else UpgradeColors.Red,
            )
        }
        Spacer(Modifier.width(8.dp))
        OutlinedButton(
            onClick = onOpenSettings,
            border = BorderStroke(1.dp, UpgradeColors.Border),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = UpgradeColors.Blue),
        ) {
            Text("رفتن به تنظیمات", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun StyleChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) UpgradeColors.Blue.copy(alpha = 0.16f) else UpgradeColors.Surface,
        border = BorderStroke(1.dp, if (selected) UpgradeColors.Blue else UpgradeColors.Border),
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) UpgradeColors.Blue else UpgradeColors.Text,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            )
        }
    }
}
