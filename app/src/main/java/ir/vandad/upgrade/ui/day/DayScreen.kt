package ir.vandad.upgrade.ui.day

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.vandad.upgrade.data.local.entity.AttachmentEntity
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.ui.components.AttachmentsSection
import ir.vandad.upgrade.ui.components.TaskEditorDialog
import ir.vandad.upgrade.ui.components.TaskFormData
import ir.vandad.upgrade.ui.components.TaskItem
import ir.vandad.upgrade.ui.components.TaskReportDialog
import ir.vandad.upgrade.ui.dashboard.DashboardCard
import ir.vandad.upgrade.ui.theme.UpgradeColors
import ir.vandad.upgrade.util.toPersianDigits
import kotlinx.coroutines.launch

@Composable
fun DayRoute(
    epochDay: Long,
    onBack: () -> Unit,
    onOpenNote: () -> Unit,
    openTaskFormInitially: Boolean = false,
) {
    val viewModel: DayViewModel = viewModel(
        key = "day_$epochDay",
        factory = DayViewModel.factory(epochDay),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    DayScreen(
        state = state,
        onBack = onBack,
        onOpenNote = onOpenNote,
        onToggleTask = viewModel::toggleTask,
        onSaveTask = viewModel::saveTask,
        onDeleteTask = viewModel::deleteTask,
        onRestoreTask = viewModel::restoreTask,
        onAddImage = { uri -> viewModel.addAttachment(uri, ir.vandad.upgrade.data.model.AttachmentType.IMAGE) },
        onAddFile = { uri -> viewModel.addAttachment(uri, ir.vandad.upgrade.data.model.AttachmentType.FILE) },
        onDeleteAttachment = viewModel::deleteAttachment,
        openTaskFormInitially = openTaskFormInitially,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayScreen(
    state: DayUiState,
    onBack: () -> Unit,
    onOpenNote: () -> Unit,
    onToggleTask: (TaskEntity, Boolean, String?) -> Unit,
    onSaveTask: (TaskEntity?, TaskFormData) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onRestoreTask: (TaskEntity) -> Unit,
    onAddImage: (Uri) -> Unit = {},
    onAddFile: (Uri) -> Unit = {},
    onDeleteAttachment: (AttachmentEntity) -> Unit = {},
    openTaskFormInitially: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onAddImage(uri)
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onAddFile(uri)
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showAddTask by remember { mutableStateOf(openTaskFormInitially) }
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
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = UpgradeColors.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = UpgradeColors.Background,
                    titleContentColor = UpgradeColors.Text,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                DashboardCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "تسک‌های این روز",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = UpgradeColors.Text,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = toPersianDigits(state.tasks.size.toString()),
                                style = MaterialTheme.typography.labelSmall,
                                color = UpgradeColors.TextMuted,
                            )
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { showAddTask = true }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(2.dp))
                                Text("افزودن تسک")
                            }
                        }
                        if (state.tasks.isEmpty()) {
                            Text(
                                text = "تسکی برای این روز نیست",
                                style = MaterialTheme.typography.bodySmall,
                                color = UpgradeColors.TextMuted,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                            Spacer(Modifier.size(8.dp))
                            Button(
                                onClick = { showAddTask = true },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = UpgradeColors.Blue,
                                    contentColor = UpgradeColors.Background,
                                ),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("افزودن تسک", style = MaterialTheme.typography.labelMedium)
                            }
                            Spacer(Modifier.size(4.dp))
                        } else {
                            state.tasks.forEach { task ->
                                val project = task.projectId?.let { id -> state.projects.firstOrNull { it.id == id } }
                                TaskItem(
                                    task = task,
                                    today = state.today,
                                    onToggle = { requestToggle(task) },
                                    onEdit = { editTaskTarget = task },
                                    onDelete = { deleteTask(task) },
                                    showProjectLabel = if (project == null) {
                                        null
                                    } else {
                                        { DayProjectLabel(project) }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            item {
                DashboardCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "نوت روز",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = UpgradeColors.Text,
                        )
                        val noteText = state.note?.contentMarkdown?.trim().orEmpty()
                        if (noteText.isNotEmpty()) {
                            Text(
                                text = noteText,
                                style = MaterialTheme.typography.bodySmall,
                                color = UpgradeColors.TextMuted,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        } else {
                            Text(
                                text = "هنوز نوتی برای این روز نیست",
                                style = MaterialTheme.typography.bodySmall,
                                color = UpgradeColors.TextMuted,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                        Spacer(Modifier.size(10.dp))
                        Button(
                            onClick = onOpenNote,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = UpgradeColors.Blue.copy(alpha = 0.16f),
                                contentColor = UpgradeColors.Blue,
                            ),
                        ) {
                            Text(
                                text = if (noteText.isNotEmpty()) "ویرایش نوت" else "نوشتن نوت",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }

            item {
                DashboardCard {
                    Box(modifier = Modifier.padding(14.dp)) {
                        AttachmentsSection(
                            attachments = state.attachments,
                            filesDir = context.filesDir,
                            onAddImage = { imagePicker.launch("image/*") },
                            onAddFile = { filePicker.launch("*/*") },
                            onDelete = onDeleteAttachment,
                        )
                    }
                }
            }
        }
    }

    if (showAddTask || editTaskTarget != null) {
        val editing = editTaskTarget
        TaskEditorDialog(
            initial = editing,
            projects = state.projects,
            stages = state.allStages,
            today = state.today,
            initialDate = state.date,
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
private fun DayProjectLabel(project: ProjectEntity) {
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
