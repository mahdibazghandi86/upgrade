package ir.vandad.upgrade.ui.notes

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ir.vandad.upgrade.UpgradeApplication
import ir.vandad.upgrade.data.local.entity.AttachmentEntity
import ir.vandad.upgrade.data.model.AttachmentType
import ir.vandad.upgrade.data.repository.AttachmentImporter
import ir.vandad.upgrade.data.repository.AttachmentRepository
import ir.vandad.upgrade.data.repository.NoteRepository
import ir.vandad.upgrade.util.toPersianDayTitle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class NoteEditorViewModel(
    private val date: LocalDate,
    private val noteRepository: NoteRepository,
    private val attachmentRepository: AttachmentRepository,
    private val attachmentImporter: AttachmentImporter,
    private val today: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {

    /** Null until the user edits the text; otherwise the current editor text. */
    private val draftFlow = MutableStateFlow<String?>(null)

    private val noteFlow = noteRepository.observeByDate(date)
    private val attachmentsFlow = noteFlow.flatMapLatest { note ->
        if (note == null) flowOf(emptyList()) else attachmentRepository.observeByNote(note.id)
    }

    val uiState: StateFlow<NoteEditorUiState> = combine(noteFlow, attachmentsFlow, draftFlow) { note, attachments, draft ->
        NoteEditorUiState(
            date = date,
            title = date.toPersianDayTitle(),
            text = draft ?: note?.contentMarkdown.orEmpty(),
            note = note,
            attachments = attachments,
            today = today(),
            loaded = true,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NoteEditorUiState(date = date, title = date.toPersianDayTitle(), today = today()),
    )

    fun onTextChange(value: String) {
        draftFlow.value = value
    }

    /** Saves the draft now. Empty text removes the note (when it has no attachments). */
    fun save() {
        val draft = draftFlow.value ?: return
        viewModelScope.launch {
            noteRepository.saveNote(date, draft)
        }
    }

    /**
     * Autosave when the editor closes. Uses its own scope, because the
     * ViewModel scope is cancelled at the same time.
     */
    fun saveOnExit() {
        val draft = draftFlow.value ?: return
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            noteRepository.saveNote(date, draft)
        }
    }

    fun addAttachment(uri: Uri, type: AttachmentType) {
        viewModelScope.launch {
            runCatching {
                val noteId = noteRepository.ensureNote(date)
                attachmentImporter.import(noteId, uri, type)
            }
        }
    }

    fun deleteAttachment(attachment: AttachmentEntity) {
        viewModelScope.launch { attachmentRepository.deleteAttachment(attachment.id) }
    }

    companion object {
        fun factory(epochDay: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as UpgradeApplication
                NoteEditorViewModel(
                    date = LocalDate.ofEpochDay(epochDay),
                    noteRepository = app.noteRepository,
                    attachmentRepository = app.attachmentRepository,
                    attachmentImporter = app.attachmentImporter,
                )
            }
        }
    }
}
