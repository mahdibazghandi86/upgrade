package ir.vandad.upgrade.ui.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.vandad.upgrade.data.local.entity.StageEntity
import ir.vandad.upgrade.data.model.Priority
import ir.vandad.upgrade.ui.components.ChoiceChip
import ir.vandad.upgrade.ui.components.priorityLabel
import ir.vandad.upgrade.ui.theme.UpgradeColors
import ir.vandad.upgrade.util.parseJalaliDate
import ir.vandad.upgrade.util.toJalali
import java.time.LocalDate

/** Simple task form for step 4: title, stage, priority, date. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddTaskDialog(
    stages: List<StageEntity>,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (title: String, stageId: Long?, priority: Priority, dueDate: LocalDate?) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var stageId by remember { mutableStateOf<Long?>(null) }
    var priority by remember { mutableStateOf(Priority.MEDIUM) }
    var dateText by remember { mutableStateOf("") }

    val parsedDate: LocalDate? = if (dateText.isBlank()) null else parseJalaliDate(dateText)
    val dateInvalid = dateText.isNotBlank() && parsedDate == null
    val canSave = title.isNotBlank() && !dateInvalid

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UpgradeColors.Surface,
        titleContentColor = UpgradeColors.Text,
        textContentColor = UpgradeColors.Text,
        title = { Text("تسک جدید") },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, stageId, priority, parsedDate) },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = UpgradeColors.Blue,
                    contentColor = UpgradeColors.Background,
                ),
            ) {
                Text("افزودن")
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

                Text("مرحله", style = MaterialTheme.typography.labelMedium, color = UpgradeColors.TextMuted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ChoiceChip(
                        label = "بدون مرحله",
                        selected = stageId == null,
                        onClick = { stageId = null },
                    )
                    stages.forEach { stage ->
                        ChoiceChip(
                            label = stage.title,
                            selected = stageId == stage.id,
                            onClick = { stageId = stage.id },
                        )
                    }
                }

                Text("اولویت", style = MaterialTheme.typography.labelMedium, color = UpgradeColors.TextMuted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Priority.entries.forEach { option ->
                        ChoiceChip(
                            label = priorityLabel(option),
                            selected = priority == option,
                            onClick = { priority = option },
                        )
                    }
                }

                Text("تاریخ", style = MaterialTheme.typography.labelMedium, color = UpgradeColors.TextMuted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ChoiceChip(
                        label = "امروز",
                        selected = parsedDate == today,
                        onClick = { dateText = today.toJalali().format() },
                    )
                    ChoiceChip(
                        label = "فردا",
                        selected = parsedDate == today.plusDays(1),
                        onClick = { dateText = today.plusDays(1).toJalali().format() },
                    )
                    ChoiceChip(
                        label = "بدون تاریخ",
                        selected = dateText.isBlank(),
                        onClick = { dateText = "" },
                    )
                }
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("تاریخ شمسی مثل ۱۴۰۵/۱۰/۰۳") },
                    singleLine = true,
                    isError = dateInvalid,
                    supportingText = if (dateInvalid) {
                        { Text("تاریخ شمسی درست نیست") }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    )
}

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
