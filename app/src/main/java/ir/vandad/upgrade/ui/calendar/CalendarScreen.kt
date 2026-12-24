package ir.vandad.upgrade.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.ui.components.TaskEditorDialog
import ir.vandad.upgrade.ui.components.TaskFormData
import ir.vandad.upgrade.ui.components.TaskItem
import ir.vandad.upgrade.ui.components.TaskReportDialog
import ir.vandad.upgrade.ui.dashboard.DashboardCard
import ir.vandad.upgrade.ui.theme.UpgradeColors
import ir.vandad.upgrade.util.toPersianDigits
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun CalendarRoute(
    onOpenDay: (LocalDate) -> Unit,
    onOpenNotes: () -> Unit,
) {
    val viewModel: CalendarViewModel = viewModel(factory = CalendarViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    CalendarScreen(
        state = state,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onGoToToday = viewModel::goToToday,
        onSelectDate = viewModel::selectDate,
        onOpenDay = onOpenDay,
        onToggleTask = viewModel::toggleTask,
        onSaveTask = viewModel::saveTask,
        onDeleteTask = viewModel::deleteTask,
        onRestoreTask = viewModel::restoreTask,
    )
}

@Composable
fun CalendarScreen(
    state: CalendarUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onGoToToday: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onToggleTask: (TaskEntity, Boolean, String?) -> Unit,
    onSaveTask: (TaskEntity?, TaskFormData) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onRestoreTask: (TaskEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showAddTask by remember { mutableStateOf(false) }
    var editTaskTarget by remember { mutableStateOf<TaskEntity?>(null) }
    var reportTaskTarget by remember { mutableStateOf<TaskEntity?>(null) }

    fun requestToggle(task: TaskEntity) {
        if (!task.isCompleted && task.reportRequired) {
            reportTaskTarget = task
        } else {
            onToggleTask(task, !task.isCompleted, null)
        }
    }

    fun deleteTask(task: TaskEntity) {
        onDeleteTask(task)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "تسک حذف شد",
                actionLabel = "بازگردانی",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) onRestoreTask(task)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(UpgradeColors.Background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                DashboardCard {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)) {
                        // Month header: previous on the right, next on the left (RTL).
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = onPreviousMonth) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "ماه قبل",
                                    tint = UpgradeColors.Text,
                                )
                            }
                            Text(
                                text = state.monthTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = UpgradeColors.Text,
                                modifier = Modifier.weight(1f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                            IconButton(onClick = onNextMonth) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronLeft,
                                    contentDescription = "ماه بعد",
                                    tint = UpgradeColors.Text,
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        Row(modifier = Modifier.fillMaxWidth()) {
                            PersianWeekdayLetters.forEach { letter ->
                                Text(
                                    text = letter,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = UpgradeColors.TextMuted,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        state.weeks.forEach { week ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                week.forEach { day ->
                                    CalendarDayCell(
                                        day = day,
                                        selected = day.date == state.selectedDate,
                                        onClick = {
                                            onSelectDate(day.date)
                                            onOpenDay(day.date)
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CalendarLegend()
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = onGoToToday) {
                                Icon(
                                    imageVector = Icons.Rounded.Today,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("برو به امروز", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            item {
                DashboardCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.selectedTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = UpgradeColors.Text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${toPersianDigits(state.selectedTasks.size.toString())} تسک",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = UpgradeColors.TextMuted,
                                )
                            }
                            TextButton(onClick = { onOpenDay(state.selectedDate) }) {
                                Text("صفحه روز", style = MaterialTheme.typography.labelMedium)
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        if (state.selectedTasks.isEmpty()) {
                            Text(
                                text = "تسکی برای این روز نیست",
                                style = MaterialTheme.typography.bodySmall,
                                color = UpgradeColors.TextMuted,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        } else {
                            state.selectedTasks.forEach { task ->
                                TaskItem(
                                    task = task,
                                    today = state.today,
                                    onToggle = { requestToggle(task) },
                                    onEdit = { editTaskTarget = task },
                                    onDelete = { deleteTask(task) },
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Button(
                            onClick = { showAddTask = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = UpgradeColors.Blue.copy(alpha = 0.16f),
                                contentColor = UpgradeColors.Blue,
                            ),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("افزودن تسک برای این روز", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp),
        )
    }

    if (showAddTask || editTaskTarget != null) {
        val editing = editTaskTarget
        TaskEditorDialog(
            initial = editing,
            projects = state.projects,
            stages = state.allStages,
            today = state.today,
            initialDate = state.selectedDate,
            onDismiss = {
                showAddTask = false
                editTaskTarget = null
            },
            onSave = { form ->
                onSaveTask(editing, form)
                showAddTask = false
                editTaskTarget = null
            },
            onDelete = if (editing != null) {
                { task ->
                    editTaskTarget = null
                    deleteTask(task)
                }
            } else {
                null
            },
        )
    }

    reportTaskTarget?.let { task ->
        TaskReportDialog(
            taskTitle = task.title,
            onDismiss = { reportTaskTarget = null },
            onSubmit = { report ->
                onToggleTask(task, true, report)
                reportTaskTarget = null
            },
        )
    }
}

@Composable
private fun CalendarDayCell(
    day: CalendarDay,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isToday = day.isToday
    val isHighlighted = selected || isToday
    val textColor = when {
        selected || isToday -> UpgradeColors.Blue
        !day.inCurrentMonth -> UpgradeColors.TextMuted.copy(alpha = 0.45f)
        else -> UpgradeColors.Text
    }
    val backgroundColor = if (selected) UpgradeColors.Blue.copy(alpha = 0.22f) else Color.Transparent
    val borderColor = if (isHighlighted) UpgradeColors.Blue else Color.Transparent

    Box(
        modifier = modifier
            .padding(2.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor)
            .border(1.5.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formatDayNumber(day.jalali.day),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Normal,
                color = textColor,
            )
            if (day.taskCount.total > 0) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (day.taskCount.allDone) UpgradeColors.Green else UpgradeColors.Blue),
                )
            } else {
                Spacer(Modifier.height(7.dp))
            }
        }
    }
}

@Composable
private fun CalendarLegend() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(UpgradeColors.Blue),
        )
        Text("تسک باز", style = MaterialTheme.typography.labelSmall, color = UpgradeColors.TextMuted)
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(UpgradeColors.Green),
        )
        Text("انجام‌شده", style = MaterialTheme.typography.labelSmall, color = UpgradeColors.TextMuted)
    }
}
