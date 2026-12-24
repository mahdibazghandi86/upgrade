package ir.vandad.upgrade.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.Priority
import ir.vandad.upgrade.data.model.RecurrenceType
import ir.vandad.upgrade.data.model.ReminderMode
import ir.vandad.upgrade.ui.theme.UpgradeColors
import ir.vandad.upgrade.util.epochDayToLocalDate
import ir.vandad.upgrade.util.toJalali
import ir.vandad.upgrade.util.toPersianDigits
import java.time.LocalDate

fun priorityLabel(priority: Priority): String = when (priority) {
    Priority.LOW -> "کم"
    Priority.MEDIUM -> "متوسط"
    Priority.HIGH -> "زیاد"
    Priority.URGENT -> "فوری"
}

fun priorityColor(priority: Priority): Color = when (priority) {
    Priority.LOW -> UpgradeColors.TextMuted
    Priority.MEDIUM -> UpgradeColors.Blue
    Priority.HIGH -> Color(0xFFF0883E)
    Priority.URGENT -> UpgradeColors.Red
}

fun jalaliDayLabel(date: LocalDate): String = toPersianDigits(date.toJalali().format())

/** Short Persian name of a reminder mode, used as the icon label beside a task. */
fun reminderModeLabel(mode: ReminderMode): String = when (mode) {
    ReminderMode.NONE -> "بدون یادآوری"
    ReminderMode.ONCE -> "یادآوری یک بار"
    ReminderMode.DAILY -> "یادآوری هر روز"
    ReminderMode.MULTIPLE -> "یادآوری چند بار در روز"
}

/** Rounded selectable chip used for filters and choices. */
@Composable
fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) UpgradeColors.Blue.copy(alpha = 0.16f) else UpgradeColors.Surface,
        border = BorderStroke(1.dp, if (selected) UpgradeColors.Blue else UpgradeColors.Border),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) UpgradeColors.Blue else UpgradeColors.Text,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
}

/**
 * One task row: tap the circle to toggle completion, menu to delete.
 * Completed tasks are muted and struck through.
 */
@Composable
fun TaskItem(
    task: TaskEntity,
    today: LocalDate,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
    showProjectLabel: (@Composable () -> Unit)? = null,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val dueDate = task.dueDateEpochDay?.epochDayToLocalDate()
    val overdue = !task.isCompleted && dueDate != null && dueDate.isBefore(today)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // The visible circle is 24dp; the touch area is 48dp as Android guidelines require.
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (task.isCompleted) UpgradeColors.Green else Color.Transparent)
                    .border(
                        width = 1.5.dp,
                        color = if (task.isCompleted) UpgradeColors.Green else UpgradeColors.TextMuted,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (task.isCompleted) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "برگرداندن به انجام‌نشده",
                        tint = UpgradeColors.Background,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (task.isCompleted) UpgradeColors.TextMuted else UpgradeColors.Text,
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (task.description.isNotBlank() && !task.isCompleted) {
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = UpgradeColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 2.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(priorityColor(task.priority)),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = priorityLabel(task.priority),
                        style = MaterialTheme.typography.labelSmall,
                        color = priorityColor(task.priority),
                    )
                }
                if (dueDate != null) {
                    Text(
                        text = jalaliDayLabel(dueDate),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (overdue) UpgradeColors.Red else UpgradeColors.TextMuted,
                    )
                }
                if (task.recurrence.type != RecurrenceType.NONE) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = "تکرار دارد",
                        tint = UpgradeColors.TextMuted,
                        modifier = Modifier.size(13.dp),
                    )
                }
                if (task.reminderMode != ReminderMode.NONE && task.reminderAtMillis != null) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = reminderModeLabel(task.reminderMode),
                        tint = UpgradeColors.Blue,
                        modifier = Modifier.size(13.dp),
                    )
                }
                if (task.reportRequired || !task.report.isNullOrBlank()) {
                    val hasReport = !task.report.isNullOrBlank()
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = if (hasReport) "گزارش ثبت شده" else "گزارش لازم دارد",
                        tint = if (hasReport) UpgradeColors.Green else UpgradeColors.TextMuted,
                        modifier = Modifier.size(13.dp),
                    )
                }
                showProjectLabel?.invoke()
            }
        }

        Box {
            IconButton(
                onClick = { menuExpanded = true },
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "گزینه‌های تسک",
                    tint = UpgradeColors.TextMuted,
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = UpgradeColors.Surface,
            ) {
                if (onEdit != null) {
                    DropdownMenuItem(
                        text = { Text("ویرایش") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text("حذف", color = UpgradeColors.Red) },
                    leadingIcon = {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = UpgradeColors.Red)
                    },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    },
                )
            }
        }
    }
}
