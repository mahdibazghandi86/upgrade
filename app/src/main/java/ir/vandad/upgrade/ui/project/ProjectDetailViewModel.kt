package ir.vandad.upgrade.ui.project

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.vandad.upgrade.UpgradeApplication
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.local.entity.StageEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.ProgressStyle
import ir.vandad.upgrade.data.repository.ProjectRepository
import ir.vandad.upgrade.data.repository.TaskRepository
import ir.vandad.upgrade.domain.ProjectProgressCalculator
import ir.vandad.upgrade.domain.StageProgress
import ir.vandad.upgrade.domain.reorderStages
import ir.vandad.upgrade.ui.components.TaskFormData
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class ProjectDetailViewModel(
    private val projectId: Long,
    private val projectRepository: ProjectRepository,
    private val taskRepository: TaskRepository,
    private val today: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {

    private val taskOrder = compareBy<TaskEntity>({ it.isCompleted }, { it.sortOrder }, { it.createdAt })

    val uiState: StateFlow<ProjectDetailUiState> = combine(
        projectRepository.observeProject(projectId),
        projectRepository.observeStages(projectId),
        projectRepository.observeProjects(),
        projectRepository.observeAllStages(),
        taskRepository.observeByProject(projectId),
    ) { project, stages, projects, allStages, tasks ->
        if (project == null) {
            ProjectDetailUiState(isLoading = false, projects = projects, allStages = allStages)
        } else {
            val progress = ProjectProgressCalculator.calculate(projectId, stages, tasks)
            val sortedStages = stages.sortedWith(compareBy({ it.sortOrder }, { it.createdAt }))
            val activeStageIds = sortedStages.map { it.id }.toSet()

            val stageItems = sortedStages.map { stage ->
                val stageTasks = tasks.filter { it.stageId == stage.id }.sortedWith(taskOrder)
                StageWithTasks(
                    stage = stage,
                    progress = progress.stages.firstOrNull { it.stageId == stage.id }
                        ?: StageProgress(stage.id, stage.title, 0, 0),
                    tasks = stageTasks,
                )
            }
            val unstaged = tasks
                .filter { it.stageId == null || it.stageId !in activeStageIds }
                .sortedWith(taskOrder)

            ProjectDetailUiState(
                isLoading = false,
                project = project,
                progress = progress,
                stages = stageItems,
                unstagedTasks = unstaged,
                projects = projects,
                allStages = allStages,
                today = today(),
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProjectDetailUiState(),
    )

    fun toggleTask(task: TaskEntity, completed: Boolean, report: String? = null) {
        viewModelScope.launch { taskRepository.setCompleted(task.id, completed, report) }
    }

    fun saveTask(existing: TaskEntity?, form: TaskFormData) {
        viewModelScope.launch {
            if (existing == null) {
                val allTasks = uiState.value.stages.flatMap { it.tasks } + uiState.value.unstagedTasks
                val nextOrder = (allTasks.maxOfOrNull { it.sortOrder } ?: -1) + 1
                taskRepository.addTask(
                    title = form.title,
                    description = form.description,
                    dueDate = form.dueDate,
                    reminderAtMillis = form.reminderAtMillis,
                    reminderMode = form.reminderMode,
                    reminderTimes = form.reminderTimes,
                    priority = form.priority,
                    projectId = form.projectId,
                    stageId = form.stageId,
                    reportRequired = form.reportRequired,
                    sortOrder = nextOrder,
                    recurrence = form.recurrence,
                )
            } else {
                taskRepository.updateTask(
                    existing.copy(
                        title = form.title,
                        description = form.description,
                        dueDateEpochDay = form.dueDate?.toEpochDay(),
                        reminderAtMillis = form.reminderAtMillis,
                        reminderMode = form.reminderMode,
                        reminderTimes = form.reminderTimes,
                        priority = form.priority,
                        projectId = form.projectId,
                        stageId = form.stageId,
                        recurrence = form.recurrence,
                        reportRequired = form.reportRequired,
                    ),
                )
            }
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch { taskRepository.softDeleteTask(task.id) }
    }

    fun restoreTask(task: TaskEntity) {
        viewModelScope.launch { taskRepository.restoreTask(task.id) }
    }

    fun addStage(title: String) {
        viewModelScope.launch {
            val nextOrder = (uiState.value.stages.maxOfOrNull { it.stage.sortOrder } ?: -1) + 1
            projectRepository.addStage(projectId = projectId, title = title.trim(), sortOrder = nextOrder)
        }
    }

    fun updateStage(stage: StageEntity, title: String) {
        viewModelScope.launch { projectRepository.updateStage(stage.copy(title = title.trim())) }
    }

    fun deleteStage(stage: StageEntity) {
        viewModelScope.launch {
            taskRepository.clearStage(stage.id)
            projectRepository.softDeleteStage(stage.id)
        }
    }

    fun moveStage(stage: StageEntity, moveUp: Boolean) {
        val orderedIds = uiState.value.stages.map { it.stage.id }
        val newOrder = reorderStages(orderedIds, stage.id, moveUp)
        if (newOrder == orderedIds) return
        viewModelScope.launch {
            newOrder.forEachIndexed { index, id ->
                projectRepository.updateStageSortOrder(id, index)
            }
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

    fun deleteProject() {
        viewModelScope.launch { projectRepository.softDeleteProject(projectId) }
    }

    companion object {
        fun factory(projectId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as UpgradeApplication
                ProjectDetailViewModel(
                    projectId = projectId,
                    projectRepository = app.projectRepository,
                    taskRepository = app.taskRepository,
                )
            }
        }
    }
}
