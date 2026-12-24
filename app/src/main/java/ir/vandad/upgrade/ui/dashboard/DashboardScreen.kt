package ir.vandad.upgrade.ui.dashboard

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.model.ProgressStyle
import ir.vandad.upgrade.ui.theme.UpgradeColors
import ir.vandad.upgrade.util.toJalali
import ir.vandad.upgrade.util.toPersianDigits
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun DashboardRoute(
    onOpenCalendar: (LocalDate) -> Unit = {},
    onOpenProject: (Long) -> Unit = {},
) {
    val viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    DashboardScreen(
        state = state,
        onAddProject = viewModel::addProject,
        onEditProject = viewModel::updateProject,
        onArchiveToggle = viewModel::setArchived,
        onDeleteProject = viewModel::deleteProject,
        onOpenCalendar = onOpenCalendar,
        onOpenProject = onOpenProject,
    )
}

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onAddProject: (title: String, description: String, colorArgb: Long, style: ProgressStyle) -> Unit,
    onEditProject: (ProjectEntity, title: String, description: String, colorArgb: Long, style: ProgressStyle) -> Unit,
    onArchiveToggle: (ProjectEntity, Boolean) -> Unit,
    onDeleteProject: (ProjectEntity) -> Unit,
    onOpenCalendar: (LocalDate) -> Unit,
    onOpenProject: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showAddDialog by remember { mutableStateOf(false) }
    var editorProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<ProjectEntity?>(null) }
    var selectedEpochDay by remember { mutableStateOf<Long?>(null) }

    val activityGrid = remember(state.todayDate, state.activityByDay) {
        buildActivityGrid(
            today = state.todayDate,
            countsByEpochDay = state.activityByDay,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(UpgradeColors.Background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                DashboardHeader(onAddClick = { showAddDialog = true })
            }
            item {
                TodaySummaryCard(state.today)
            }
            item {
                DashboardCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "فعالیت",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = UpgradeColors.Text,
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "یک سال گذشته",
                                style = MaterialTheme.typography.labelSmall,
                                color = UpgradeColors.TextMuted,
                            )
                        }
                        Spacer(Modifier.size(12.dp))
                        ActivityGrid(
                            grid = activityGrid,
                            selectedEpochDay = selectedEpochDay,
                            onDayClick = { day ->
                                selectedEpochDay = day.date.toEpochDay()
                                val countText = if (day.count == 0) {
                                    "بدون تسک"
                                } else {
                                    "${toPersianDigits(day.count.toString())} تسک"
                                }
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(
                                        message = "${day.date.toJalali().formatPersian()} — $countText",
                                    )
                                }
                                onOpenCalendar(day.date)
                            },
                        )
                        Spacer(Modifier.size(10.dp))
                        ActivityLegend()
                    }
                }
            }

            if (state.activeProjects.isEmpty()) {
                item {
                    EmptyProjectsCard(onCreateClick = { showAddDialog = true })
                }
            } else {
                item { SectionTitle("پروژه‌ها") }
                items(state.activeProjects, key = { it.project.id }) { card ->
                    ProjectCard(
                        card = card,
                        archived = false,
                        onOpen = { onOpenProject(card.project.id) },
                        onEdit = { editorProject = card.project },
                        onToggleArchive = { onArchiveToggle(card.project, true) },
                        onDelete = { deleteTarget = card.project },
                    )
                }
            }

            if (state.archivedProjects.isNotEmpty()) {
                item { SectionTitle("آرشیو") }
                items(state.archivedProjects, key = { it.project.id }) { card ->
                    ProjectCard(
                        card = card,
                        archived = true,
                        onOpen = { onOpenProject(card.project.id) },
                        onEdit = { editorProject = card.project },
                        onToggleArchive = { onArchiveToggle(card.project, false) },
                        onDelete = { deleteTarget = card.project },
                    )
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

    if (showAddDialog) {
        ProjectEditorDialog(
            initial = null,
            defaultStyle = state.defaultProgressStyle,
            onDismiss = { showAddDialog = false },
            onConfirm = { title, description, colorArgb, style ->
                onAddProject(title, description, colorArgb, style)
                showAddDialog = false
            },
        )
    }

    editorProject?.let { project ->
        ProjectEditorDialog(
            initial = project,
            defaultStyle = state.defaultProgressStyle,
            onDismiss = { editorProject = null },
            onConfirm = { title, description, colorArgb, style ->
                onEditProject(project, title, description, colorArgb, style)
                editorProject = null
            },
        )
    }

    deleteTarget?.let { project ->
        DeleteProjectDialog(
            projectTitle = project.title,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                onDeleteProject(project)
                deleteTarget = null
            },
        )
    }
}

@Composable
private fun DashboardHeader(onAddClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "داشبورد",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = UpgradeColors.Text,
        )
        Spacer(Modifier.weight(1f))
        FilledTonalButton(
            onClick = onAddClick,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = UpgradeColors.Blue.copy(alpha = 0.16f),
                contentColor = UpgradeColors.Blue,
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(text = "افزودن پروژه", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun TodaySummaryCard(summary: TodaySummary) {
    DashboardCard {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "امروز",
                style = MaterialTheme.typography.labelMedium,
                color = UpgradeColors.TextMuted,
            )
            Spacer(Modifier.size(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                SummaryStat(
                    label = "تسک‌های امروز",
                    value = summary.total,
                    valueColor = UpgradeColors.Text,
                    modifier = Modifier.weight(1f),
                )
                SummaryStat(
                    label = "انجام‌شده",
                    value = summary.completed,
                    valueColor = UpgradeColors.Green,
                    modifier = Modifier.weight(1f),
                )
                SummaryStat(
                    label = "عقب‌افتاده",
                    value = summary.overdue,
                    valueColor = if (summary.overdue > 0) UpgradeColors.Red else UpgradeColors.TextMuted,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SummaryStat(
    label: String,
    value: Int,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = toPersianDigits(value.toString()),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = UpgradeColors.TextMuted,
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = UpgradeColors.Text,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun EmptyProjectsCard(onCreateClick: () -> Unit) {
    DashboardCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(UpgradeColors.Background, RoundedCornerShape(14.dp))
                    .border(1.dp, UpgradeColors.Border, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = UpgradeColors.Blue,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = "هنوز پروژه‌ای نساختی",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = UpgradeColors.Text,
            )
            Text(
                text = "اولین پروژه‌ات را بساز و مرحله‌به‌مرحله پیش برو.",
                style = MaterialTheme.typography.bodySmall,
                color = UpgradeColors.TextMuted,
            )
            Spacer(Modifier.size(2.dp))
            Button(
                onClick = onCreateClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = UpgradeColors.Blue,
                    contentColor = UpgradeColors.Background,
                ),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("ساخت پروژه")
            }
        }
    }
}
