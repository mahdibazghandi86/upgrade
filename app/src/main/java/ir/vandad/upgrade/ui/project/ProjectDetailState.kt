package ir.vandad.upgrade.ui.project

import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.local.entity.StageEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.domain.ProjectProgress
import ir.vandad.upgrade.domain.StageProgress
import java.time.LocalDate

data class StageWithTasks(
    val stage: StageEntity,
    val progress: StageProgress,
    val tasks: List<TaskEntity>,
)

data class ProjectDetailUiState(
    val isLoading: Boolean = true,
    val project: ProjectEntity? = null,
    val progress: ProjectProgress = ProjectProgress(0, 0, 0, emptyList()),
    val stages: List<StageWithTasks> = emptyList(),
    val unstagedTasks: List<TaskEntity> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val allStages: List<StageEntity> = emptyList(),
    val today: LocalDate = LocalDate.now(),
)
