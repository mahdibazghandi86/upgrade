package ir.vandad.upgrade.ui.notes

import ir.vandad.upgrade.data.local.entity.AttachmentEntity
import ir.vandad.upgrade.data.local.entity.DailyNoteEntity
import java.time.LocalDate

data class NoteEditorUiState(
    val date: LocalDate = LocalDate.now(),
    val title: String = "",
    val text: String = "",
    val note: DailyNoteEntity? = null,
    val attachments: List<AttachmentEntity> = emptyList(),
    val today: LocalDate = LocalDate.now(),
    val loaded: Boolean = false,
)
