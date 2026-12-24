package ir.vandad.upgrade.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.vandad.upgrade.UpgradeApplication
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.repository.ProjectRepository
import ir.vandad.upgrade.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TasksUiState(
    val filter: TaskFilter = TaskFilter.ALL,
    val groups: List<TaskDateGroup> = emptyList(),
    val totalCount: Int = 0,
    val projectsById: Map<Long, ProjectEntity> = emptyMap(),
    val today: LocalDate = LocalDate.now(),
)

class TasksViewModel(
    private val taskRepository: TaskRepository,
    private val projectRepository: ProjectRepository,
    private val today: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {

    private val filter = MutableStateFlow(TaskFilter.ALL)

    val uiState: StateFlow<TasksUiState> = combine(
        taskRepository.observeAll(),
        projectRepository.observeProjects(),
        filter,
    ) { tasks, projects, selectedFilter ->
        val day = today()
        val filtered = filterTasks(tasks, selectedFilter, day)
        TasksUiState(
            filter = selectedFilter,
            groups = groupTasksByDate(filtered, day),
            totalCount = tasks.size,
            projectsById = projects.associateBy { it.id },
            today = day,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasksUiState(),
    )

    fun setFilter(value: TaskFilter) {
        filter.value = value
    }

    fun toggleTask(task: TaskEntity, completed: Boolean, report: String? = null) {
        viewModelScope.launch { taskRepository.setCompleted(task.id, completed, report) }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch { taskRepository.softDeleteTask(task.id) }
    }

    fun restoreTask(task: TaskEntity) {
        viewModelScope.launch { taskRepository.restoreTask(task.id) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as UpgradeApplication
                TasksViewModel(app.taskRepository, app.projectRepository)
            }
        }
    }
}
