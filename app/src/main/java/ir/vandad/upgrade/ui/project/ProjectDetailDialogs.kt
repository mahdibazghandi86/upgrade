package ir.vandad.upgrade.ui.project

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ir.vandad.upgrade.data.local.entity.StageEntity
import ir.vandad.upgrade.ui.theme.UpgradeColors

@Composable
fun StageEditorDialog(
    initial: StageEntity?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UpgradeColors.Surface,
        titleContentColor = UpgradeColors.Text,
        textContentColor = UpgradeColors.Text,
        title = { Text(if (initial == null) "مرحله جدید" else "ویرایش مرحله") },
        confirmButton = {
            Button(
                onClick = { onConfirm(title) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = UpgradeColors.Blue,
                    contentColor = UpgradeColors.Background,
                ),
            ) {
                Text(if (initial == null) "افزودن" else "ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = UpgradeColors.TextMuted)
            }
        },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("عنوان مرحله") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    )
}

@Composable
fun DeleteStageDialog(
    stageTitle: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UpgradeColors.Surface,
        titleContentColor = UpgradeColors.Text,
        textContentColor = UpgradeColors.TextMuted,
        title = { Text("حذف مرحله") },
        text = { Text("مرحله «$stageTitle» حذف شود؟ تسک‌های آن حذف نمی‌شوند و به بخش «بدون مرحله» می‌روند.") },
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
