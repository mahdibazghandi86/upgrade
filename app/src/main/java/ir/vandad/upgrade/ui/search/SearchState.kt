package ir.vandad.upgrade.ui.search

import ir.vandad.upgrade.data.local.entity.DailyNoteEntity
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.local.entity.StageEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.util.toJalaliPersianString
import ir.vandad.upgrade.util.toPersianDayTitle
import java.time.LocalDate

enum class SearchFilter(val label: String) {
    ALL("همه"),
    TASKS("تسک‌ها"),
    NOTES("نوت‌ها"),
}

data class TaskSearchItem(
    val task: TaskEntity,
    val projectTitle: String?,
)

data class NoteSearchItem(
    val epochDay: Long,
    val date: LocalDate,
    val dateTitle: String,
    val snippet: String,
    val highlightQuery: String,
)

data class SearchUiState(
    val query: String = "",
    val filter: SearchFilter = SearchFilter.ALL,
    val openOnly: Boolean = false,
    /** The query whose results are shown (after the debounce delay). */
    val appliedQuery: String = "",
    val tasks: List<TaskSearchItem> = emptyList(),
    val notes: List<NoteSearchItem> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val stages: List<StageEntity> = emptyList(),
    val today: LocalDate = LocalDate.now(),
) {
    val hasQuery: Boolean get() = query.isNotBlank()

    /** True while the user is typing and the results of the new text are not ready. */
    val isSearching: Boolean get() = hasQuery && appliedQuery != query.trim()

    /** True when a finished search for the current text returned nothing in the visible sections. */
    fun isSectionEmpty(section: SearchFilter): Boolean = when (section) {
        SearchFilter.TASKS -> tasks.isEmpty()
        SearchFilter.NOTES -> notes.isEmpty()
        SearchFilter.ALL -> tasks.isEmpty() && notes.isEmpty()
    }
}

/**
 * One line of a note for the search result. It prefers the line that contains the
 * query, then the name of the matched attachment, then the first line of the note.
 */
fun noteSearchSnippet(note: DailyNoteEntity, matchedAttachments: String?, query: String): String {
    val normalizedQuery = SearchNormalizer.normalize(query)
    val lines = note.contentMarkdown
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toList()
    val matchingLine = lines.firstOrNull { SearchNormalizer.normalize(it).contains(normalizedQuery) }
    if (matchingLine != null) return matchingLine
    if (!matchedAttachments.isNullOrBlank()) return "اتچ: $matchedAttachments"
    return lines.firstOrNull() ?: "نوت بدون متن"
}

fun LocalDate.searchDateTitle(): String = toPersianDayTitle()
