package ir.vandad.upgrade.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.vandad.upgrade.UpgradeApplication
import ir.vandad.upgrade.data.local.dao.NoteSearchRow
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.repository.ProjectRepository
import ir.vandad.upgrade.data.repository.SearchRepository
import ir.vandad.upgrade.data.repository.TaskRepository
import ir.vandad.upgrade.ui.components.TaskFormData
import ir.vandad.upgrade.util.toPersianDayTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private data class SearchData(
    val query: String = "",
    val tasks: List<TaskEntity> = emptyList(),
    val notes: List<NoteSearchRow> = emptyList(),
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val searchRepository: SearchRepository,
    private val taskRepository: TaskRepository,
    projectRepository: ProjectRepository,
    private val today: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val filterFlow = MutableStateFlow(SearchFilter.ALL)
    private val openOnlyFlow = MutableStateFlow(false)
    private val refreshFlow = MutableStateFlow(0)

    /** Search runs 300 ms after the last key press, so typing stays smooth. */
    private val debouncedQuery = queryFlow
        .debounce(300)
        .map { it.trim() }
        .distinctUntilChanged()

    private val resultsFlow: Flow<SearchData> = combine(
        debouncedQuery,
        filterFlow,
        openOnlyFlow,
        refreshFlow,
    ) { query, filter, openOnly, _ ->
        Triple(query, filter, openOnly)
    }.flatMapLatest { (query, filter, openOnly) ->
        flow {
            if (query.isEmpty()) {
                emit(SearchData())
                return@flow
            }
            val data = withContext(Dispatchers.IO) {
                val tasks = if (filter != SearchFilter.NOTES) {
                    searchRepository.searchTasks(query, openOnly)
                } else {
                    emptyList()
                }
                val notes = if (filter != SearchFilter.TASKS) {
                    searchRepository.searchNotes(query)
                } else {
                    emptyList()
                }
                SearchData(query = query, tasks = tasks, notes = notes)
            }
            emit(data)
        }
    }

    private val projectData = combine(
        projectRepository.observeProjects(),
        projectRepository.observeAllStages(),
    ) { projects, stages -> projects to stages }

    val uiState: StateFlow<SearchUiState> = combine(
        resultsFlow,
        queryFlow,
        filterFlow,
        openOnlyFlow,
        projectData,
    ) { data, query, filter, openOnly, (projects, stages) ->
        val projectsById = projects.associateBy { it.id }
        SearchUiState(
            query = query,
            filter = filter,
            openOnly = openOnly,
            appliedQuery = data.query,
            tasks = data.tasks.map { task ->
                TaskSearchItem(task, task.projectId?.let { projectsById[it]?.title })
            },
            notes = data.notes.map { row ->
                val date = LocalDate.ofEpochDay(row.note.dateEpochDay)
                NoteSearchItem(
                    epochDay = row.note.dateEpochDay,
                    date = date,
                    dateTitle = date.toPersianDayTitle(),
                    snippet = noteSearchSnippet(row.note, row.matchedAttachments, data.query),
                    highlightQuery = data.query,
                )
            },
            projects = projects,
            stages = stages,
            today = today(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState(today = today()),
    )

    fun onQueryChange(value: String) {
        queryFlow.value = value
    }

    fun setFilter(filter: SearchFilter) {
        filterFlow.value = filter
    }

    fun toggleOpenOnly() {
        openOnlyFlow.value = !openOnlyFlow.value
    }

    /** Saves an edited task from the shared form and refreshes the results. */
    fun saveTask(existing: TaskEntity?, form: TaskFormData) {
        if (existing == null) return
        viewModelScope.launch {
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
            refreshFlow.value += 1
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            taskRepository.softDeleteTask(task.id)
            refreshFlow.value += 1
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as UpgradeApplication
                SearchViewModel(app.searchRepository, app.taskRepository, app.projectRepository)
            }
        }
    }
}
