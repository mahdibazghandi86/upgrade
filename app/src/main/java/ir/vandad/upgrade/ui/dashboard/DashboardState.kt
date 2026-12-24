package ir.vandad.upgrade.ui.dashboard

import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.model.ProgressStyle
import ir.vandad.upgrade.domain.ProjectProgress
import java.time.LocalDate

data class ProjectCardUi(
    val project: ProjectEntity,
    val progress: ProjectProgress,
)

data class TodaySummary(
    val total: Int = 0,
    val completed: Int = 0,
    val overdue: Int = 0,
)

data class DashboardUiState(
    val isLoading: Boolean = true,
    val activeProjects: List<ProjectCardUi> = emptyList(),
    val archivedProjects: List<ProjectCardUi> = emptyList(),
    val today: TodaySummary = TodaySummary(),
    val activityByDay: Map<Long, Int> = emptyMap(),
    val defaultProgressStyle: ProgressStyle = ProgressStyle.CIRCLE,
    val todayDate: LocalDate = LocalDate.now(),
)
