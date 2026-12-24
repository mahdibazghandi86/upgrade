package ir.vandad.upgrade.ui.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.ui.components.ChoiceChip
import ir.vandad.upgrade.ui.components.TaskEditorDialog
import ir.vandad.upgrade.ui.components.TaskFormData
import ir.vandad.upgrade.ui.theme.UpgradeColors
import ir.vandad.upgrade.util.toJalaliPersianString
import ir.vandad.upgrade.util.toPersianDigits
import java.time.LocalDate

@Composable
fun SearchRoute(
    onBack: () -> Unit,
    onOpenNote: (epochDay: Long) -> Unit,
) {
    val viewModel: SearchViewModel = viewModel(factory = SearchViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SearchScreen(
        state = state,
        onBack = onBack,
        onQueryChange = viewModel::onQueryChange,
        onFilterChange = viewModel::setFilter,
        onOpenOnlyToggle = viewModel::toggleOpenOnly,
        onOpenNote = onOpenNote,
        onSaveTask = viewModel::saveTask,
        onDeleteTask = viewModel::deleteTask,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    state: SearchUiState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onOpenOnlyToggle: () -> Unit,
    onOpenNote: (epochDay: Long) -> Unit,
    onSaveTask: (TaskEntity?, TaskFormData) -> Unit = { _, _ -> },
    onDeleteTask: (TaskEntity) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }

    // Focus the search field and show the keyboard when the page opens.
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = UpgradeColors.Background,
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
                        text = "جستجو",
                        style = MaterialTheme.typography.titleMedium,
                        color = UpgradeColors.Text,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = UpgradeColors.Background,
                    titleContentColor = UpgradeColors.Text,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .focusRequester(focusRequester),
                placeholder = { Text("جستجو در تسک‌ها و نوت‌ها") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = UpgradeColors.TextMuted,
                    )
                },
                trailingIcon = if (state.query.isNotEmpty()) {
                    {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "پاک کردن متن",
                                tint = UpgradeColors.TextMuted,
                            )
                        }
                    }
                } else {
                    null
                },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchFilter.entries.forEach { option ->
                    ChoiceChip(
                        label = option.label,
                        selected = state.filter == option,
                        onClick = { onFilterChange(option) },
                    )
                }
                if (state.filter == SearchFilter.TASKS) {
                    ChoiceChip(
                        label = "فقط تسک‌های انجام‌نشده",
                        selected = state.openOnly,
                        onClick = onOpenOnlyToggle,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!state.hasQuery) {
                    item {
                        InitialSearchMessage()
                    }
                } else {
                    if (state.filter != SearchFilter.NOTES) {
                        if (state.tasks.isNotEmpty()) {
                            item(key = "tasks_header") {
                                SectionHeader("تسک‌ها", state.tasks.size)
                            }
                        }
                        if (state.tasks.isEmpty()) {
                            item(key = "tasks_empty") {
                                ResultMessage(if (state.isSearching) "در حال جستجو…" else "نتیجه‌ای پیدا نشد")
                            }
                        } else {
                            items(state.tasks, key = { "task_${it.task.id}" }) { item ->
                                TaskResultRow(task = item.task, projectTitle = item.projectTitle, onClick = {
                                    editingTask = item.task
                                })
                            }
                        }
                    }

                    if (state.filter != SearchFilter.TASKS) {
                        if (state.notes.isNotEmpty()) {
                            item(key = "notes_header") {
                                SectionHeader("نوت‌ها", state.notes.size)
                            }
                        }
                        if (state.notes.isEmpty()) {
                            item(key = "notes_empty") {
                                ResultMessage(if (state.isSearching) "در حال جستجو…" else "نتیجه‌ای پیدا نشد")
                            }
                        } else {
                            items(state.notes, key = { "note_${it.epochDay}" }) { item ->
                                NoteResultRow(item = item, onClick = { onOpenNote(item.epochDay) })
                            }
                        }
                    }
                }
            }
        }
    }

    editingTask?.let { task ->
        TaskEditorDialog(
            initial = task,
            projects = state.projects,
            stages = state.stages,
            today = state.today,
            onDismiss = { editingTask = null },
            onSave = { form ->
                onSaveTask(task, form)
                editingTask = null
            },
            onDelete = { deleted ->
                onDeleteTask(deleted)
                editingTask = null
            },
        )
    }
}

@Composable
private fun SectionHeader(title: String, count: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = UpgradeColors.Text,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = toPersianDigits(count.toString()),
            style = MaterialTheme.typography.labelSmall,
            color = UpgradeColors.TextMuted,
        )
    }
}

@Composable
private fun ResultMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = UpgradeColors.TextMuted,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
    )
}

@Composable
private fun InitialSearchMessage() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = UpgradeColors.TextMuted,
            modifier = Modifier.size(42.dp),
        )
        Text(
            text = "برای جستجو تایپ کن",
            style = MaterialTheme.typography.bodyMedium,
            color = UpgradeColors.TextMuted,
        )
    }
}

@Composable
private fun TaskResultRow(
    task: TaskEntity,
    projectTitle: String?,
    onClick: () -> Unit,
) {
    val dateText = task.dueDateEpochDay
        ?.let { LocalDate.ofEpochDay(it).toJalaliPersianString() }
        ?: "بدون تاریخ"
    ResultCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (task.isCompleted) "انجام‌شده" else "انجام‌نشده",
                tint = if (task.isCompleted) UpgradeColors.Green else UpgradeColors.Blue,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (task.isCompleted) UpgradeColors.TextMuted else UpgradeColors.Text,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!projectTitle.isNullOrBlank()) {
                        Text(
                            text = projectTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = UpgradeColors.Blue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = UpgradeColors.TextMuted,
                    )
                    Text(
                        text = if (task.isCompleted) "انجام‌شده" else "انجام‌نشده",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (task.isCompleted) UpgradeColors.Green else UpgradeColors.TextMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteResultRow(
    item: NoteSearchItem,
    onClick: () -> Unit,
) {
    ResultCard(onClick = onClick) {
        Column {
            Text(
                text = item.dateTitle,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = UpgradeColors.Text,
            )
            HighlightedText(
                text = item.snippet,
                highlight = item.highlightQuery,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}

@Composable
private fun ResultCard(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = UpgradeColors.Surface,
        border = BorderStroke(1.dp, UpgradeColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            content()
        }
    }
}

/** One line of note text with the found word highlighted. */
@Composable
fun HighlightedText(
    text: String,
    highlight: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    val annotated: AnnotatedString = remember(text, highlight) {
        val range = SearchNormalizer.highlightRange(text, highlight)
        if (range == null) {
            AnnotatedString(text)
        } else {
            buildAnnotatedString {
                append(text.substring(0, range.first))
                withStyle(
                    SpanStyle(
                        fontWeight = FontWeight.Bold,
                        color = UpgradeColors.Blue,
                        background = UpgradeColors.Blue.copy(alpha = 0.16f),
                    ),
                ) {
                    append(text.substring(range.first, range.last + 1))
                }
                append(text.substring(range.last + 1))
            }
        }
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.bodySmall,
        color = UpgradeColors.TextMuted,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
