package ir.vandad.upgrade.ui.components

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
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.model.Priority
import ir.vandad.upgrade.ui.theme.UpgradeColors

/** Simple dialog to add a task on a fixed day: title, priority, optional project. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddTaskForDayDialog(
    dayTitle: String,
    projects: List<ProjectEntity>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, priority: Priority, projectId: Long?) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(Priority.MEDIUM) }
    var projectId by remember { mutableStateOf<Long?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UpgradeColors.Surface,
        titleContentColor = UpgradeColors.Text,
        textContentColor = UpgradeColors.Text,
        title = { Text("تسک جدید") },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, priority, projectId) },
                enabled = title.isNotBlank(),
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
                Text(
                    text = dayTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = UpgradeColors.TextMuted,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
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
                if (projects.isNotEmpty()) {
                    Text("پروژه", style = MaterialTheme.typography.labelMedium, color = UpgradeColors.TextMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ChoiceChip(
                            label = "بدون پروژه",
                            selected = projectId == null,
                            onClick = { projectId = null },
                        )
                        projects.forEach { project ->
                            ChoiceChip(
                                label = project.title,
                                selected = projectId == project.id,
                                onClick = { projectId = project.id },
                            )
                        }
                    }
                }
            }
        },
    )
}
