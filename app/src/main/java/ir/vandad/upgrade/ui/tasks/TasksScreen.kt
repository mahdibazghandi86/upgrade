package ir.vandad.upgrade.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.ui.components.ChoiceChip
import ir.vandad.upgrade.ui.components.TaskItem
import ir.vandad.upgrade.ui.components.TaskReportDialog
import ir.vandad.upgrade.ui.dashboard.DashboardCard
import ir.vandad.upgrade.ui.theme.UpgradeColors
import ir.vandad.upgrade.util.toPersianDigits
import kotlinx.coroutines.launch

@Composable
fun TasksRoute() {
    val viewModel: TasksViewModel = viewModel(factory = TasksViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    TasksScreen(
        state = state,
        onFilterChange = viewModel::setFilter,
        onToggleTask = viewModel::toggleTask,
        onDeleteTask = viewModel::deleteTask,
        onRestoreTask = viewModel::restoreTask,
    )
}

@Composable
fun TasksScreen(
    state: TasksUiState,
    onFilterChange: (TaskFilter) -> Unit,
    onToggleTask: (TaskEntity, Boolean, String?) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onRestoreTask: (TaskEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TaskFilter.entries.forEach { option ->
                        ChoiceChip(
                            label = option.label,
                            selected = state.filter == option,
                            onClick = { onFilterChange(option) },
                        )
                    }
                }
            }

            if (state.groups.isEmpty()) {
                item {
                    DashboardCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (state.totalCount == 0) {
                                    "هنوز تسکی نداری"
                                } else {
                                    "تسکی با این فیلتر نیست"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = UpgradeColors.Text,
                            )
                            Text(
                                text = if (state.totalCount == 0) {
                                    "از صفحه پروژه، تسک جدید اضافه کن."
                                } else {
                                    "فیلتر دیگری را امتحان کن."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = UpgradeColors.TextMuted,
                            )
                        }
                    }
                }
            }

            state.groups.forEach { group ->
                item(key = "header_${group.epochDay ?: -1}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = group.label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = UpgradeColors.Text,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = toPersianDigits(group.tasks.size.toString()),
                            style = MaterialTheme.typography.labelSmall,
                            color = UpgradeColors.TextMuted,
                        )
                    }
                }
                item(key = "group_${group.epochDay ?: -1}") {
                    DashboardCard {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            group.tasks.forEach { task ->
                                val project = task.projectId?.let { state.projectsById[it] }
                                TaskItem(
                                    task = task,
                                    today = state.today,
                                    onToggle = { requestToggle(task) },
                                    onDelete = { deleteTask(task) },
                                    showProjectLabel = if (project == null) {
                                        null
                                    } else {
                                        { ProjectLabel(project) }
                                    },
                                )
                            }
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
private fun ProjectLabel(project: ProjectEntity) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(Color(project.colorArgb)),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = project.title,
            style = MaterialTheme.typography.labelSmall,
            color = UpgradeColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
