package ir.vandad.upgrade.ui.project

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.local.entity.StageEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.ProgressStyle
import ir.vandad.upgrade.ui.components.TaskEditorDialog
import ir.vandad.upgrade.ui.components.TaskFormData
import ir.vandad.upgrade.ui.components.TaskItem
import ir.vandad.upgrade.ui.components.TaskReportDialog
import ir.vandad.upgrade.ui.dashboard.DeleteProjectDialog
import ir.vandad.upgrade.ui.dashboard.DashboardCard
import ir.vandad.upgrade.ui.dashboard.ProjectEditorDialog
import ir.vandad.upgrade.ui.theme.UpgradeColors
import ir.vandad.upgrade.util.toPersianDigits
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun ProjectDetailRoute(
    projectId: Long,
    onBack: () -> Unit,
) {
    val viewModel: ProjectDetailViewModel = viewModel(
        key = "project_$projectId",
        factory = ProjectDetailViewModel.factory(projectId),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ProjectDetailScreen(
        state = state,
        onBack = onBack,
        onToggleTask = viewModel::toggleTask,
        onSaveTask = viewModel::saveTask,
        onDeleteTask = viewModel::deleteTask,
        onRestoreTask = viewModel::restoreTask,
        onAddStage = viewModel::addStage,
        onEditStage = viewModel::updateStage,
        onDeleteStage = viewModel::deleteStage,
        onMoveStage = viewModel::moveStage,
        onEditProject = viewModel::updateProject,
        onConfirmDeleteProject = {
            viewModel.deleteProject()
            onBack()
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailScreen(
    state: ProjectDetailUiState,
    onBack: () -> Unit,
    onToggleTask: (TaskEntity, Boolean, String?) -> Unit,
    onSaveTask: (TaskEntity?, TaskFormData) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onRestoreTask: (TaskEntity) -> Unit,
    onAddStage: (String) -> Unit,
    onEditStage: (StageEntity, String) -> Unit,
    onDeleteStage: (StageEntity) -> Unit,
    onMoveStage: (StageEntity, Boolean) -> Unit,
    onEditProject: (ProjectEntity, String, String, Long, ProgressStyle) -> Unit,
    onConfirmDeleteProject: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val project = state.project
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showEditProject by remember { mutableStateOf(false) }
    var showDeleteProject by remember { mutableStateOf(false) }
    var showAddTask by remember { mutableStateOf(false) }
    var addTaskStageId by remember { mutableStateOf<Long?>(null) }
    var editTaskTarget by remember { mutableStateOf<TaskEntity?>(null) }
    var reportTaskTarget by remember { mutableStateOf<TaskEntity?>(null) }
    var showAddStage by remember { mutableStateOf(false) }
    var editStageTarget by remember { mutableStateOf<StageEntity?>(null) }
    var deleteStageTarget by remember { mutableStateOf<StageEntity?>(null) }
    var headerMenuExpanded by remember { mutableStateOf(false) }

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

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = UpgradeColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = UpgradeColors.Text,
                        )
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (project != null) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(project.colorArgb)),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = project.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = UpgradeColors.Text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            Text("پروژه", style = MaterialTheme.typography.titleMedium, color = UpgradeColors.Text)
                        }
                    }
                },
                actions = {
                    if (project != null) {
                        Box {
                            IconButton(onClick = { headerMenuExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "گزینه‌های پروژه",
                                    tint = UpgradeColors.Text,
                                )
                            }
                            DropdownMenu(
                                expanded = headerMenuExpanded,
                                onDismissRequest = { headerMenuExpanded = false },
                                containerColor = UpgradeColors.Surface,
                            ) {
                                DropdownMenuItem(
                                    text = { Text("ویرایش") },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                    onClick = {
                                        headerMenuExpanded = false
                                        showEditProject = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("حذف", color = UpgradeColors.Red) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = UpgradeColors.Red)
                                    },
                                    onClick = {
                                        headerMenuExpanded = false
                                        showDeleteProject = true
                                    },
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = UpgradeColors.Background,
                    titleContentColor = UpgradeColors.Text,
                ),
            )
        },
        floatingActionButton = {
            if (project != null) {
                ExtendedFloatingActionButton(
                    onClick = { showAddTask = true },
                    containerColor = UpgradeColors.Blue,
                    contentColor = UpgradeColors.Background,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("افزودن تسک") },
                )
            }
        },
    ) { innerPadding ->
        if (project == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (state.isLoading) "" else "پروژه پیدا نشد",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UpgradeColors.TextMuted,
                )
            }
        } else {
            val projectColor = Color(project.colorArgb)
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    ProjectProgressCard(
                        project = project,
                        state = state,
                        projectColor = projectColor,
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "مراحل",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = UpgradeColors.Text,
                        )
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { showAddStage = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("افزودن مرحله")
                        }
                    }
                }

                if (state.stages.isEmpty() && state.unstagedTasks.isEmpty()) {
                    item {
                        DashboardCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "هنوز مرحله یا تسکی نداری",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = UpgradeColors.Text,
                                )
                                Text(
                                    text = "مرحله بساز و کارها را دسته‌بندی کن، یا با دکمه افزودن تسک شروع کن.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = UpgradeColors.TextMuted,
                                )
                                Spacer(Modifier.height(4.dp))
                                Button(
                                    onClick = { showAddTask = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = UpgradeColors.Blue,
                                        contentColor = UpgradeColors.Background,
                                    ),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("افزودن تسک")
                                }
                            }
                        }
                    }
                }

                items(state.stages.size, key = { "stage_${state.stages[it].stage.id}" }) { index ->
                    val stageItem = state.stages[index]
                    StageCard(
                        stageItem = stageItem,
                        projectColor = projectColor,
                        canMoveUp = index > 0,
                        canMoveDown = index < state.stages.lastIndex,
                        today = state.today,
                        onToggleTask = ::requestToggle,
                        onEditTask = { task -> editTaskTarget = task },
                        onDeleteTask = ::deleteTask,
                        onMoveUp = { onMoveStage(stageItem.stage, true) },
                        onMoveDown = { onMoveStage(stageItem.stage, false) },
                        onEdit = { editStageTarget = stageItem.stage },
                        onDelete = { deleteStageTarget = stageItem.stage },
                        onAddTask = { addTaskStageId = stageItem.stage.id },
                    )
                }

                if (state.unstagedTasks.isNotEmpty()) {
                    item {
                        Text(
                            text = "بدون مرحله",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = UpgradeColors.Text,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    item {
                        DashboardCard {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                state.unstagedTasks.forEach { task ->
                                    TaskItem(
                                        task = task,
                                        today = state.today,
                                        onToggle = { requestToggle(task) },
                                        onEdit = { editTaskTarget = task },
                                        onDelete = { deleteTask(task) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (project != null && showEditProject) {
        ProjectEditorDialog(
            initial = project,
            defaultStyle = project.progressStyle,
            onDismiss = { showEditProject = false },
            onConfirm = { title, description, colorArgb, style ->
                onEditProject(project, title, description, colorArgb, style)
                showEditProject = false
            },
        )
    }

    if (project != null && showDeleteProject) {
        DeleteProjectDialog(
            projectTitle = project.title,
            onDismiss = { showDeleteProject = false },
            onConfirm = {
                showDeleteProject = false
                onConfirmDeleteProject()
            },
        )
    }

    if (project != null && (showAddTask || editTaskTarget != null || addTaskStageId != null)) {
        val editing = editTaskTarget
        TaskEditorDialog(
            initial = editing,
            projects = state.projects,
            stages = state.allStages,
            today = state.today,
            initialProjectId = project.id,
            initialDate = state.today,
            defaultStageId = addTaskStageId,
            onDismiss = {
                showAddTask = false
                editTaskTarget = null
                addTaskStageId = null
            },
            onSave = { form ->
                onSaveTask(editing, form)
                showAddTask = false
                editTaskTarget = null
                addTaskStageId = null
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

    if (showAddStage) {
        StageEditorDialog(
            initial = null,
            onDismiss = { showAddStage = false },
            onConfirm = { title ->
                onAddStage(title)
                showAddStage = false
            },
        )
    }

    editStageTarget?.let { stage ->
        StageEditorDialog(
            initial = stage,
            onDismiss = { editStageTarget = null },
            onConfirm = { title ->
                onEditStage(stage, title)
                editStageTarget = null
            },
        )
    }

    deleteStageTarget?.let { stage ->
        DeleteStageDialog(
            stageTitle = stage.title,
            onDismiss = { deleteStageTarget = null },
            onConfirm = {
                onDeleteStage(stage)
                deleteStageTarget = null
            },
        )
    }
}

@Composable
private fun ProjectProgressCard(
    project: ProjectEntity,
    state: ProjectDetailUiState,
    projectColor: Color,
) {
    val progress = state.progress
    val percentText = "${toPersianDigits(progress.percent.toString())}٪"
    DashboardCard {
        Column(modifier = Modifier.padding(16.dp)) {
            if (project.progressStyle == ProgressStyle.CIRCLE) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { progress.fraction },
                            modifier = Modifier.size(76.dp),
                            color = projectColor,
                            trackColor = UpgradeColors.Border,
                            strokeWidth = 6.dp,
                            strokeCap = StrokeCap.Round,
                        )
                        Text(
                            text = percentText,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = UpgradeColors.Text,
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "پیشرفت پروژه",
                            style = MaterialTheme.typography.labelMedium,
                            color = UpgradeColors.TextMuted,
                        )
                        Text(
                            text = "${toPersianDigits(progress.completedTasks.toString())} از ${toPersianDigits(progress.totalTasks.toString())} تسک",
                            style = MaterialTheme.typography.bodyMedium,
                            color = UpgradeColors.Text,
                        )
                        if (project.description.isNotBlank()) {
                            Text(
                                text = project.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = UpgradeColors.TextMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "پیشرفت پروژه",
                        style = MaterialTheme.typography.labelMedium,
                        color = UpgradeColors.TextMuted,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = percentText,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = projectColor,
                    )
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = projectColor,
                    trackColor = UpgradeColors.Border,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${toPersianDigits(progress.completedTasks.toString())} از ${toPersianDigits(progress.totalTasks.toString())} تسک",
                    style = MaterialTheme.typography.labelSmall,
                    color = UpgradeColors.TextMuted,
                )
                if (project.description.isNotBlank()) {
                    Text(
                        text = project.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = UpgradeColors.TextMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StageCard(
    stageItem: StageWithTasks,
    projectColor: Color,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    today: LocalDate,
    onToggleTask: (TaskEntity) -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddTask: () -> Unit,
) {
    val stage = stageItem.stage
    val progress = stageItem.progress
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = UpgradeColors.Surface,
        border = BorderStroke(1.dp, UpgradeColors.Border),
    ) {
        Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stage.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = UpgradeColors.Text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${toPersianDigits(progress.percent.toString())}٪",
                            style = MaterialTheme.typography.labelSmall,
                            color = projectColor,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "(${toPersianDigits(progress.completedTasks.toString())} از ${toPersianDigits(progress.totalTasks.toString())})",
                            style = MaterialTheme.typography.labelSmall,
                            color = UpgradeColors.TextMuted,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress.fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = projectColor,
                        trackColor = UpgradeColors.Border,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                    )
                }
                Spacer(Modifier.width(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = canMoveUp,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "انتقال مرحله به بالا",
                            tint = if (canMoveUp) UpgradeColors.TextMuted else UpgradeColors.Border,
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = canMoveDown,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "انتقال مرحله به پایین",
                            tint = if (canMoveDown) UpgradeColors.TextMuted else UpgradeColors.Border,
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "گزینه‌های مرحله",
                                tint = UpgradeColors.TextMuted,
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = UpgradeColors.Surface,
                        ) {
                            DropdownMenuItem(
                                text = { Text("ویرایش") },
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onEdit()
                                },
                            )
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

            Spacer(Modifier.height(4.dp))

            if (stageItem.tasks.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "تسکی در این مرحله نیست",
                        style = MaterialTheme.typography.bodySmall,
                        color = UpgradeColors.TextMuted,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onAddTask) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("افزودن تسک", style = MaterialTheme.typography.labelMedium)
                    }
                }
            } else {
                stageItem.tasks.forEach { task ->
                    TaskItem(
                        task = task,
                        today = today,
                        onToggle = { onToggleTask(task) },
                        onEdit = { onEditTask(task) },
                        onDelete = { onDeleteTask(task) },
                    )
                }
            }
        }
    }
}
