package ir.vandad.upgrade.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.model.ProgressStyle
import ir.vandad.upgrade.ui.theme.UpgradeColors

val ProjectPalette: List<Long> = listOf(
    0xFF58A6FF, // blue
    0xFF3FB950, // green
    0xFFBC8CFF, // purple
    0xFFF0883E, // orange
    0xFFF778BA, // pink
    0xFFF85149, // red
)

@Composable
fun ProjectEditorDialog(
    initial: ProjectEntity?,
    defaultStyle: ProgressStyle,
    onDismiss: () -> Unit,
    onConfirm: (title: String, description: String, colorArgb: Long, style: ProgressStyle) -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var colorArgb by remember { mutableLongStateOf(initial?.colorArgb ?: ProjectPalette.first()) }
    var style by remember { mutableStateOf(initial?.progressStyle ?: defaultStyle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UpgradeColors.Surface,
        titleContentColor = UpgradeColors.Text,
        textContentColor = UpgradeColors.Text,
        title = { Text(if (initial == null) "پروژه جدید" else "ویرایش پروژه") },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, description, colorArgb, style) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = UpgradeColors.Blue,
                    contentColor = UpgradeColors.Background,
                ),
            ) {
                Text(if (initial == null) "ساخت" else "ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = UpgradeColors.TextMuted)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیح (اختیاری)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("رنگ", style = MaterialTheme.typography.labelMedium, color = UpgradeColors.TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProjectPalette.forEach { color ->
                        val selected = color == colorArgb
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(color))
                                .then(
                                    if (selected) {
                                        Modifier.border(2.dp, UpgradeColors.Text, CircleShape)
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable { colorArgb = color },
                        )
                    }
                }
                Text("نوار پیشرفت", style = MaterialTheme.typography.labelMedium, color = UpgradeColors.TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StyleOption("دایره‌ای", selected = style == ProgressStyle.CIRCLE) { style = ProgressStyle.CIRCLE }
                    StyleOption("خطی", selected = style == ProgressStyle.LINEAR) { style = ProgressStyle.LINEAR }
                }
                Spacer(Modifier.height(2.dp))
            }
        },
    )
}

@Composable
private fun StyleOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) UpgradeColors.Blue.copy(alpha = 0.16f) else UpgradeColors.Background,
        border = BorderStroke(1.dp, if (selected) UpgradeColors.Blue else UpgradeColors.Border),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) UpgradeColors.Blue else UpgradeColors.Text,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
fun DeleteProjectDialog(
    projectTitle: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UpgradeColors.Surface,
        titleContentColor = UpgradeColors.Text,
        textContentColor = UpgradeColors.TextMuted,
        title = { Text("حذف پروژه") },
        text = { Text("پروژه «$projectTitle» حذف شود؟ تسک‌های آن حذف نمی‌شوند و بدون پروژه می‌مانند.") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = UpgradeColors.Red,
                    contentColor = UpgradeColors.Background,
                ),
            ) {
                Text("حذف")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = UpgradeColors.TextMuted)
            }
        },
    )
}
