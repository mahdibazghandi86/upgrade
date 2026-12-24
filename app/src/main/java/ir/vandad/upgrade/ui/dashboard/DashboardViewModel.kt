package ir.vandad.upgrade.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.vandad.upgrade.UpgradeApplication
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.model.ProgressStyle
import ir.vandad.upgrade.data.repository.ActivityRepository
import ir.vandad.upgrade.data.repository.ProjectRepository
import ir.vandad.upgrade.data.repository.TaskRepository
import ir.vandad.upgrade.data.settings.SettingsRepository
import ir.vandad.upgrade.domain.ProjectProgressCalculator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class DashboardViewModel(
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository,
    private val activityRepository: ActivityRepository,
    private val settingsRepository: SettingsRepository,
    private val today: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        projectRepository.observeProjects(),
        projectRepository.observeAllStages(),
        taskRepository.observeAll(),
        activityRepository.observeAll(),
        settingsRepository.defaultProgressStyle,
    ) { projects, stages, tasks, activity, defaultStyle ->
        val day = today()
        val todayEpochDay = day.toEpochDay()

        val active = mutableListOf<ProjectCardUi>()
        val archived = mutableListOf<ProjectCardUi>()
        projects.forEach { project ->
            val card = ProjectCardUi(
                project = project,
                progress = ProjectProgressCalculator.calculate(project.id, stages, tasks),
            )
            if (project.isArchived) archived += card else active += card
        }

        val todaysTasks = tasks.filter { it.dueDateEpochDay == todayEpochDay }
        val summary = TodaySummary(
            total = todaysTasks.size,
            completed = todaysTasks.count { it.isCompleted },
            overdue = tasks.count { task ->
                !task.isCompleted && task.dueDateEpochDay != null && task.dueDateEpochDay < todayEpochDay
            },
        )

        DashboardUiState(
            isLoading = false,
            activeProjects = active,
            archivedProjects = archived,
            today = summary,
            activityByDay = activity.associate { it.dateEpochDay to it.completedCount },
            defaultProgressStyle = defaultStyle,
            todayDate = day,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )

    fun addProject(title: String, description: String, colorArgb: Long, style: ProgressStyle) {
        viewModelScope.launch {
            projectRepository.addProject(
                title = title.trim(),
                description = description.trim(),
                colorArgb = colorArgb,
                progressStyle = style,
            )
        }
    }

    fun updateProject(project: ProjectEntity, title: String, description: String, colorArgb: Long, style: ProgressStyle) {
        viewModelScope.launch {
            projectRepository.updateProject(
                project.copy(
                    title = title.trim(),
                    description = description.trim(),
                    colorArgb = colorArgb,
                    progressStyle = style,
                ),
            )
        }
    }

    fun setArchived(project: ProjectEntity, archived: Boolean) {
        viewModelScope.launch { projectRepository.setArchived(project.id, archived) }
    }

    fun deleteProject(project: ProjectEntity) {
        viewModelScope.launch { projectRepository.softDeleteProject(project.id) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as UpgradeApplication
                DashboardViewModel(
                    projectRepository = app.projectRepository,
                    taskRepository = app.taskRepository,
                    activityRepository = app.activityRepository,
                    settingsRepository = app.settings,
                )
            }
        }
    }
}
