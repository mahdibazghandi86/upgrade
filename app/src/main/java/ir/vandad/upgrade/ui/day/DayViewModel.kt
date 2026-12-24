package ir.vandad.upgrade.ui.day

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.vandad.upgrade.UpgradeApplication
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.repository.NoteRepository
import ir.vandad.upgrade.data.repository.ProjectRepository
import ir.vandad.upgrade.data.repository.TaskRepository
import ir.vandad.upgrade.ui.components.TaskFormData
import ir.vandad.upgrade.util.toPersianDayTitle
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class DayViewModel(
    private val date: LocalDate,
    private val taskRepository: TaskRepository,
    private val noteRepository: NoteRepository,
    private val projectRepository: ProjectRepository,
    private val today: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {

    val uiState: StateFlow<DayUiState> = combine(
        taskRepository.observeByDate(date),
        noteRepository.observeByDate(date),
        projectRepository.observeProjects(),
        projectRepository.observeAllStages(),
    ) { tasks, note, projects, allStages ->
        DayUiState(
            isLoading = false,
            date = date,
            title = date.toPersianDayTitle(),
            tasks = tasks.sortedWith(
                compareBy<TaskEntity>({ it.isCompleted }, { it.priority.ordinal * -1 }, { it.sortOrder }, { it.createdAt }),
            ),
            note = note,
            projects = projects,
            allStages = allStages,
            today = today(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DayUiState(date = date, title = date.toPersianDayTitle()),
    )

    fun saveTask(existing: TaskEntity?, form: TaskFormData) {
        viewModelScope.launch {
            if (existing == null) {
                val nextOrder = (uiState.value.tasks.maxOfOrNull { it.sortOrder } ?: -1) + 1
                taskRepository.addTask(
                    title = form.title,
                    description = form.description,
                    dueDate = form.dueDate,
                    reminderAtMillis = form.reminderAtMillis,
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
        fun factory(epochDay: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as UpgradeApplication
                DayViewModel(
                    date = LocalDate.ofEpochDay(epochDay),
                    taskRepository = app.taskRepository,
                    noteRepository = app.noteRepository,
                    projectRepository = app.projectRepository,
                )
            }
        }
    }
}
