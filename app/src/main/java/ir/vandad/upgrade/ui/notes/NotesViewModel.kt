package ir.vandad.upgrade.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.vandad.upgrade.UpgradeApplication
import ir.vandad.upgrade.data.local.entity.DailyNoteEntity
import ir.vandad.upgrade.data.repository.NoteRepository
import ir.vandad.upgrade.util.toPersianDayTitle
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class NoteListItem(
    val epochDay: Long,
    val date: LocalDate,
    val dateTitle: String,
    val snippet: String,
)

data class NotesUiState(
    val notes: List<NoteListItem> = emptyList(),
    val today: LocalDate = LocalDate.now(),
)

/** First non-empty line of the note with markdown markers removed, for the list. */
fun noteSnippet(markdown: String): String {
    val line = markdown.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: ""
    val plain = line
        .replace(Regex("^#{1,6}\\s+"), "")
        .replace(Regex("^>\\s*"), "")
        .replace(Regex("^[-*+]\\s+(\\[[ xX]]\\s+)?"), "")
        .replace(Regex("^\\d+[.)]\\s+"), "")
        .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
        .replace("**", "")
        .replace("__", "")
        .replace("`", "")
        .trim()
    return plain.ifBlank { "نوت بدون متن" }
}

private fun DailyNoteEntity.toListItem(): NoteListItem {
    val date = LocalDate.ofEpochDay(dateEpochDay)
    return NoteListItem(
        epochDay = dateEpochDay,
        date = date,
        dateTitle = date.toPersianDayTitle(),
        snippet = noteSnippet(contentMarkdown),
    )
}

class NotesViewModel(
    noteRepository: NoteRepository,
    private val today: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {

    val uiState: StateFlow<NotesUiState> = noteRepository.observeAll()
        .map { notes ->
            NotesUiState(
                notes = notes
                    .sortedByDescending { it.dateEpochDay }
                    .map { it.toListItem() },
                today = today(),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = NotesUiState(today = today()),
        )

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as UpgradeApplication
                NotesViewModel(app.noteRepository)
            }
        }
    }
}
