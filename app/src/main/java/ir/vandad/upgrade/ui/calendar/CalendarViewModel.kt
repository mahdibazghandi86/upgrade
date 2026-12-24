package ir.vandad.upgrade.ui.calendar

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
import ir.vandad.upgrade.util.jalaliMonthTitle
import ir.vandad.upgrade.util.jalaliToLocalDate
import ir.vandad.upgrade.util.toJalali
import ir.vandad.upgrade.util.toPersianDayTitle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class CalendarUiState(
    val year: Int = 1405,
    val month: Int = 1,
    val monthTitle: String = "",
    val weeks: List<List<CalendarDay>> = emptyList(),
    val selectedDate: LocalDate = LocalDate.now(),
    val selectedTitle: String = "",
    val selectedTasks: List<TaskEntity> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val today: LocalDate = LocalDate.now(),
)

class CalendarViewModel(
    private val taskRepository: TaskRepository,
    private val projectRepository: ProjectRepository,
    private val today: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {

    private val initialToday = today()
    private val monthFlow = MutableStateFlow(
        initialToday.toJalali().let { it.year to it.month },
    )
    private val selectedFlow = MutableStateFlow(initialToday)

    val uiState: StateFlow<CalendarUiState> = combine(
        taskRepository.observeAll(),
        projectRepository.observeProjects(),
        monthFlow,
        selectedFlow,
    ) { tasks, projects, (year, month), selected ->
        val day = today()
        val counts = tasks
            .filter { it.dueDateEpochDay != null }
            .groupBy { it.dueDateEpochDay!! }
            .mapValues { (_, dayTasks) ->
                DayTaskCount(
                    total = dayTasks.size,
                    open = dayTasks.count { !it.isCompleted },
                )
            }
        val selectedTasks = tasks
            .filter { it.dueDateEpochDay == selected.toEpochDay() }
            .sortedWith(compareBy<TaskEntity>({ it.isCompleted }, { it.priority.ordinal * -1 }, { it.sortOrder }))

        CalendarUiState(
            year = year,
            month = month,
            monthTitle = jalaliMonthTitle(year, month),
            weeks = buildMonthWeeks(year, month, day, counts),
            selectedDate = selected,
            selectedTitle = selected.toPersianDayTitle(),
            selectedTasks = selectedTasks,
            projects = projects,
            today = day,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarUiState(),
    )

    fun previousMonth() = changeMonth(next = false)

    fun nextMonth() = changeMonth(next = true)

    private fun changeMonth(next: Boolean) {
        val (year, month) = monthFlow.value
        val target = if (next) nextJalaliMonth(year, month) else previousJalaliMonth(year, month)
        monthFlow.value = target
        ensureSelectedInMonth(target.first, target.second)
    }

    private fun ensureSelectedInMonth(year: Int, month: Int) {
        val selectedJalali = selectedFlow.value.toJalali()
        if (selectedJalali.year == year && selectedJalali.month == month) return
        val day = today()
        val todayJalali = day.toJalali()
        selectedFlow.value = if (todayJalali.year == year && todayJalali.month == month) {
            day
        } else {
            jalaliToLocalDate(year, month, 1)
        }
    }

    fun goToToday() {
        val day = today()
        val jalali = day.toJalali()
        monthFlow.value = jalali.year to jalali.month
        selectedFlow.value = day
    }

    /** Selects a day. If it belongs to another month, the grid moves to that month. */
    fun selectDate(date: LocalDate) {
        selectedFlow.value = date
        val jalali = date.toJalali()
        if (monthFlow.value != (jalali.year to jalali.month)) {
            monthFlow.value = jalali.year to jalali.month
        }
    }

    fun addTaskForDay(
        date: LocalDate,
        title: String,
        priority: ir.vandad.upgrade.data.model.Priority,
        projectId: Long?,
    ) {
        viewModelScope.launch {
            val nextOrder = (uiState.value.selectedTasks.maxOfOrNull { it.sortOrder } ?: -1) + 1
            taskRepository.addTask(
                title = title.trim(),
                dueDate = date,
                priority = priority,
                projectId = projectId,
                sortOrder = nextOrder,
            )
        }
    }

    fun toggleTask(task: TaskEntity, completed: Boolean) {
        viewModelScope.launch { taskRepository.setCompleted(task.id, completed) }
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
                CalendarViewModel(app.taskRepository, app.projectRepository)
            }
        }
    }
}
