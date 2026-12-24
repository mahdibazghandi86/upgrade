package ir.vandad.upgrade.ui.day

import ir.vandad.upgrade.data.local.entity.AttachmentEntity
import ir.vandad.upgrade.data.local.entity.DailyNoteEntity
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.local.entity.StageEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import java.time.LocalDate

data class DayUiState(
    val isLoading: Boolean = true,
    val date: LocalDate = LocalDate.now(),
    val title: String = "",
    val tasks: List<TaskEntity> = emptyList(),
    val note: DailyNoteEntity? = null,
    val attachments: List<AttachmentEntity> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val allStages: List<StageEntity> = emptyList(),
    val today: LocalDate = LocalDate.now(),
)
