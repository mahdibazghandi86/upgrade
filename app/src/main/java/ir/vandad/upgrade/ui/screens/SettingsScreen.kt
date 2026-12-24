package ir.vandad.upgrade.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.vandad.upgrade.R
import ir.vandad.upgrade.UpgradeApplication
import ir.vandad.upgrade.data.model.ProgressStyle
import ir.vandad.upgrade.ui.theme.UpgradeColors

@Composable
fun SettingsRoute() {
    val app = LocalContext.current.applicationContext as UpgradeApplication
    val defaultStyle by app.settings.defaultProgressStyle.collectAsStateWithLifecycle()
    SettingsScreen(
        defaultProgressStyle = defaultStyle,
        onDefaultProgressStyleChange = app.settings::setDefaultProgressStyle,
    )
}

@Composable
fun SettingsScreen(
    defaultProgressStyle: ProgressStyle,
    onDefaultProgressStyleChange: (ProgressStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(UpgradeColors.Background)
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
        Text(
            text = stringResource(R.string.placeholder_hint),
            style = MaterialTheme.typography.bodySmall,
            color = UpgradeColors.TextMuted,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun StyleChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) UpgradeColors.Blue.copy(alpha = 0.16f) else UpgradeColors.Surface,
        border = BorderStroke(1.dp, if (selected) UpgradeColors.Blue else UpgradeColors.Border),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) UpgradeColors.Blue else UpgradeColors.Text,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
        )
    }
}
