package ir.vandad.upgrade.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.local.entity.StageEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.Priority
import ir.vandad.upgrade.data.model.RecurrenceType
import ir.vandad.upgrade.data.model.TaskRecurrence
import ir.vandad.upgrade.data.model.weekdayBit
import ir.vandad.upgrade.ui.calendar.PersianWeekdayLetters
import ir.vandad.upgrade.ui.calendar.buildMonthWeeks
import ir.vandad.upgrade.ui.calendar.formatDayNumber
import ir.vandad.upgrade.ui.calendar.nextJalaliMonth
import ir.vandad.upgrade.ui.calendar.previousJalaliMonth
import ir.vandad.upgrade.ui.theme.UpgradeColors
import ir.vandad.upgrade.util.jalaliMonthTitle
import ir.vandad.upgrade.util.persianWeekdayName
import ir.vandad.upgrade.util.toJalali
import ir.vandad.upgrade.util.toPersianDayTitle
import ir.vandad.upgrade.util.toPersianDigits
import java.time.DayOfWeek
import java.time.LocalDate

/** Values of the shared task form. */
data class TaskFormData(
    val title: String,
    val description: String,
    val dueDate: LocalDate?,
    val priority: Priority,
    val projectId: Long?,
    val stageId: Long?,
    val recurrence: TaskRecurrence,
    val reportRequired: Boolean,
)

private val WeekDaysInOrder: List<DayOfWeek> = listOf(
    DayOfWeek.SATURDAY,
    DayOfWeek.SUNDAY,
    DayOfWeek.MONDAY,
    DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY,
)

/** Mutable state of the shared task form. */
@Stable
class TaskEditorState(
    initial: TaskEntity?,
    private val today: LocalDate,
    initialProjectId: Long?,
    initialDate: LocalDate?,
    initialStageId: Long?,
) {
    private val initialRecurrence: TaskRecurrence = initial?.recurrence ?: TaskRecurrence()

    val isEditing: Boolean = initial != null
    val dialogTitle: String = if (initial == null) "تسک جدید" else "ویرایش تسک"

    private val initialDueDate: LocalDate? = if (initial != null) {
        initial.dueDateEpochDay?.let { LocalDate.ofEpochDay(it) }
    } else {
        initialDate ?: today
    }

    var title by mutableStateOf(initial?.title ?: "")
    var description by mutableStateOf(initial?.description ?: "")
    var dueDate by mutableStateOf(initialDueDate)
    var priority by mutableStateOf(initial?.priority ?: Priority.MEDIUM)
    var projectId by mutableStateOf(initial?.projectId ?: initialProjectId)
    var stageId by mutableStateOf(initial?.stageId ?: initialStageId)
    var reportRequired by mutableStateOf(initial?.reportRequired ?: false)

    var recurrenceType by mutableStateOf(
        when (initialRecurrence.type) {
            RecurrenceType.WEEKLY, RecurrenceType.WEEKLY_DAYS -> RecurrenceType.WEEKLY_DAYS
            RecurrenceType.DAILY -> RecurrenceType.DAILY
            else -> RecurrenceType.NONE
        },
    )

    var weeklyMask by mutableIntStateOf(
        when (initialRecurrence.type) {
            RecurrenceType.WEEKLY_DAYS -> initialRecurrence.weekdaysMask
            RecurrenceType.WEEKLY -> weekdayBit((initialDueDate ?: today).dayOfWeek)
            else -> 0
        },
    )

    val canSave: Boolean get() = title.isNotBlank()

    fun selectProject(id: Long?) {
        if (projectId != id) {
            projectId = id
            stageId = null
        }
    }

    fun selectWeekly() {
        recurrenceType = RecurrenceType.WEEKLY_DAYS
        if (weeklyMask == 0) {
            weeklyMask = weekdayBit((dueDate ?: today).dayOfWeek)
        }
    }

    fun toggleWeekday(day: DayOfWeek) {
        weeklyMask = weeklyMask xor weekdayBit(day)
    }

    fun toFormData(projectStages: List<StageEntity>): TaskFormData {
        val recurrence = when (recurrenceType) {
            RecurrenceType.DAILY -> TaskRecurrence(
                type = RecurrenceType.DAILY,
                endEpochDay = initialRecurrence.endEpochDay,
            )
            RecurrenceType.WEEKLY_DAYS -> {
                val mask = if (weeklyMask == 0) {
                    weekdayBit((dueDate ?: today).dayOfWeek)
                } else {
                    weeklyMask
                }
                TaskRecurrence(
                    type = RecurrenceType.WEEKLY_DAYS,
                    weekdaysMask = mask,
                    endEpochDay = initialRecurrence.endEpochDay,
                )
            }
            else -> TaskRecurrence(type = RecurrenceType.NONE)
        }
        return TaskFormData(
            title = title.trim(),
            description = description.trim(),
            dueDate = dueDate,
            priority = priority,
            projectId = projectId,
            stageId = stageId?.takeIf { id -> projectStages.any { it.id == id } },
            recurrence = recurrence,
            reportRequired = reportRequired,
        )
    }
}

@Composable
fun rememberTaskEditorState(
    initial: TaskEntity?,
    today: LocalDate,
    initialProjectId: Long? = null,
    initialDate: LocalDate? = null,
    defaultStageId: Long? = null,
): TaskEditorState = remember(initial, today, initialProjectId, initialDate, defaultStageId) {
    TaskEditorState(
        initial = initial,
        today = today,
        initialProjectId = initialProjectId,
        initialDate = initialDate,
        initialStageId = defaultStageId,
    )
}

/**
 * Shared create/edit task form used by the project page, day page and calendar.
 * [initial] is null for a new task. For a new task [initialProjectId] and
 * [initialDate] give the default project and date.
 */
@Composable
fun TaskEditorDialog(
    initial: TaskEntity?,
    projects: List<ProjectEntity>,
    stages: List<StageEntity>,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (TaskFormData) -> Unit,
    onDelete: ((TaskEntity) -> Unit)? = null,
    initialProjectId: Long? = null,
    initialDate: LocalDate? = null,
    defaultStageId: Long? = null,
) {
    val state = rememberTaskEditorState(
        initial = initial,
        today = today,
        initialProjectId = initialProjectId,
        initialDate = initialDate,
        defaultStageId = defaultStageId,
    )

    Dialog(onDismissRequest = onDismiss) {
        TaskEditorCard(
            state = state,
            projects = projects,
            stages = stages,
            today = today,
            onDismiss = onDismiss,
            onSave = { onSave(state.toFormData(stages.filter { it.projectId == state.projectId })) },
            onDelete = if (initial != null && onDelete != null) {
                { onDelete(initial) }
            } else {
                null
            },
        )
    }
}

/** The card of the task form. Previewing it does not need a dialog window. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskEditorCard(
    state: TaskEditorState,
    projects: List<ProjectEntity>,
    stages: List<StageEntity>,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier,
    maxFieldsHeight: androidx.compose.ui.unit.Dp = 500.dp,
) {
    val projectStages = if (state.projectId == null) emptyList() else stages.filter { it.projectId == state.projectId }
    var showDatePicker by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = UpgradeColors.Surface,
        border = BorderStroke(1.dp, UpgradeColors.Border),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = state.dialogTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = UpgradeColors.Text,
            )
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxFieldsHeight)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = state.title,
                    onValueChange = { state.title = it },
                    label = { Text("عنوان") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.description,
                    onValueChange = { state.description = it },
                    label = { Text("توضیح کوتاه (اختیاری)") },
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("تاریخ", style = MaterialTheme.typography.labelMedium, color = UpgradeColors.TextMuted)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = UpgradeColors.Background,
                    border = BorderStroke(1.dp, UpgradeColors.Border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showDatePicker = true },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = UpgradeColors.Blue,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = state.dueDate?.toPersianDayTitle() ?: "بدون تاریخ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (state.dueDate != null) UpgradeColors.Text else UpgradeColors.TextMuted,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "تغییر",
                            style = MaterialTheme.typography.labelMedium,
                            color = UpgradeColors.Blue,
                        )
                    }
                }

                Text("اولویت", style = MaterialTheme.typography.labelMedium, color = UpgradeColors.TextMuted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Priority.entries.forEach { option ->
                        PriorityChip(
                            priority = option,
                            selected = state.priority == option,
                            onClick = { state.priority = option },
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
                            selected = state.projectId == null,
                            onClick = { state.selectProject(null) },
                        )
                        projects.forEach { project ->
                            ChoiceChip(
                                label = project.title,
                                selected = state.projectId == project.id,
                                onClick = { state.selectProject(project.id) },
                            )
                        }
                    }
                }

                if (state.projectId != null && projectStages.isNotEmpty()) {
                    Text("مرحله", style = MaterialTheme.typography.labelMedium, color = UpgradeColors.TextMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ChoiceChip(
                            label = "بدون مرحله",
                            selected = state.stageId == null,
                            onClick = { state.stageId = null },
                        )
                        projectStages.forEach { stage ->
                            ChoiceChip(
                                label = stage.title,
                                selected = state.stageId == stage.id,
                                onClick = { state.stageId = stage.id },
                            )
                        }
                    }
                }

                Text("تکرار", style = MaterialTheme.typography.labelMedium, color = UpgradeColors.TextMuted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ChoiceChip(
                        label = "بدون تکرار",
                        selected = state.recurrenceType == RecurrenceType.NONE,
                        onClick = { state.recurrenceType = RecurrenceType.NONE },
                    )
                    ChoiceChip(
                        label = "روزانه",
                        selected = state.recurrenceType == RecurrenceType.DAILY,
                        onClick = { state.recurrenceType = RecurrenceType.DAILY },
                    )
                    ChoiceChip(
                        label = "هفتگی",
                        selected = state.recurrenceType == RecurrenceType.WEEKLY_DAYS,
                        onClick = { state.selectWeekly() },
                    )
                }
                if (state.recurrenceType == RecurrenceType.WEEKLY_DAYS) {
                    Text(
                        text = "روزهای هفته",
                        style = MaterialTheme.typography.labelSmall,
                        color = UpgradeColors.TextMuted,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        WeekDaysInOrder.forEach { day ->
                            val selected = (state.weeklyMask and weekdayBit(day)) != 0
                            ChoiceChip(
                                label = persianWeekdayName(day),
                                selected = selected,
                                onClick = { state.toggleWeekday(day) },
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "گزارش برای این تسک می‌خواهم",
                            style = MaterialTheme.typography.bodyMedium,
                            color = UpgradeColors.Text,
                        )
                        Text(
                            text = "بعد از تیک زدن، متن گزارش پرسیده می‌شود.",
                            style = MaterialTheme.typography.labelSmall,
                            color = UpgradeColors.TextMuted,
                        )
                    }
                    Switch(
                        checked = state.reportRequired,
                        onCheckedChange = { state.reportRequired = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = UpgradeColors.Background,
                            checkedTrackColor = UpgradeColors.Blue,
                            uncheckedThumbColor = UpgradeColors.TextMuted,
                            uncheckedTrackColor = UpgradeColors.Surface,
                            uncheckedBorderColor = UpgradeColors.Border,
                        ),
                    )
                }

                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, UpgradeColors.Red.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = UpgradeColors.Red),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("حذف تسک")
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss) {
                    Text("انصراف", color = UpgradeColors.TextMuted)
                }
                Spacer(Modifier.width(6.dp))
                Button(
                    onClick = onSave,
                    enabled = state.canSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UpgradeColors.Blue,
                        contentColor = UpgradeColors.Background,
                    ),
                ) {
                    Text("ذخیره")
                }
            }
        }
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialDate = state.dueDate,
            today = today,
            onDismiss = { showDatePicker = false },
            onSelect = { picked ->
                state.dueDate = picked
                showDatePicker = false
            },
        )
    }
}

/** Priority chip with the GitHub-style palette color. */
@Composable
fun PriorityChip(
    priority: Priority,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val color = priorityColor(priority)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) color.copy(alpha = 0.18f) else UpgradeColors.Surface,
        border = BorderStroke(1.dp, if (selected) color else UpgradeColors.Border),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = priorityLabel(priority),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) color else UpgradeColors.Text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

/**
 * Jalali date picker: change year and month, then tap a day.
 * "امروز" and "بدون تاریخ" are quick choices.
 */
@Composable
fun JalaliDatePickerDialog(
    initialDate: LocalDate?,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSelect: (LocalDate?) -> Unit,
) {
    val startJalali = (initialDate ?: today).toJalali()
    var year by remember { mutableIntStateOf(startJalali.year) }
    var month by remember { mutableIntStateOf(startJalali.month) }

    val weeks = remember(year, month, today) { buildMonthWeeks(year, month, today) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UpgradeColors.Surface,
        titleContentColor = UpgradeColors.Text,
        textContentColor = UpgradeColors.Text,
        title = {
            Text(
                text = "انتخاب تاریخ شمسی",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن", color = UpgradeColors.TextMuted)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { onSelect(today) }) {
                    Text("امروز", style = MaterialTheme.typography.labelMedium)
                }
                TextButton(onClick = { onSelect(null) }) {
                    Text("بدون تاریخ", style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { year -= 1 }) {
                        Text("سال قبل", style = MaterialTheme.typography.labelMedium)
                    }
                    Text(
                        text = toPersianDigits(year.toString()),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = UpgradeColors.Text,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { year += 1 }) {
                        Text("سال بعد", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = {
                        val (newYear, newMonth) = previousJalaliMonth(year, month)
                        year = newYear
                        month = newMonth
                    }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "ماه قبل", tint = UpgradeColors.Text)
                    }
                    Text(
                        text = jalaliMonthTitle(year, month),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = UpgradeColors.Text,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = {
                        val (newYear, newMonth) = nextJalaliMonth(year, month)
                        year = newYear
                        month = newMonth
                    }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "ماه بعد", tint = UpgradeColors.Text)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    PersianWeekdayLetters.forEach { letter ->
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelSmall,
                            color = UpgradeColors.TextMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                weeks.forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        week.forEach { day ->
                            val selected = day.date == initialDate
                            val todayCell = day.date == today
                            val textColor = when {
                                selected || todayCell -> UpgradeColors.Blue
                                !day.inCurrentMonth -> UpgradeColors.TextMuted.copy(alpha = 0.45f)
                                else -> UpgradeColors.Text
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(2.dp)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) UpgradeColors.Blue.copy(alpha = 0.22f) else Color.Transparent)
                                    .border(
                                        width = 1.dp,
                                        color = if (selected || todayCell) UpgradeColors.Blue else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp),
                                    )
                                    .clickable { onSelect(day.date) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = formatDayNumber(day.jalali.day),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textColor,
                                )
                            }
                        }
                    }
                }
            }
        },
    )
}

/** Simple dialog that asks for the optional report text when completing a task. */
@Composable
fun TaskReportDialog(
    taskTitle: String,
    onDismiss: () -> Unit,
    onSubmit: (String?) -> Unit,
) {
    var report by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UpgradeColors.Surface,
        titleContentColor = UpgradeColors.Text,
        textContentColor = UpgradeColors.Text,
        title = { Text("گزارش تسک") },
        confirmButton = {
            Button(
                onClick = { onSubmit(report) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = UpgradeColors.Blue,
                    contentColor = UpgradeColors.Background,
                ),
            ) {
                Text("ثبت و انجام")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = UpgradeColors.TextMuted)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = taskTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = UpgradeColors.TextMuted,
                )
                OutlinedTextField(
                    value = report,
                    onValueChange = { report = it },
                    label = { Text("گزارش (اختیاری)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    )
}
