package ir.vandad.upgrade

import ir.vandad.upgrade.data.local.entity.ActivityEntryEntity
import ir.vandad.upgrade.data.local.entity.AttachmentEntity
import ir.vandad.upgrade.data.local.entity.DailyNoteEntity
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.local.entity.StageEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.AttachmentType
import ir.vandad.upgrade.data.model.Priority
import ir.vandad.upgrade.data.model.ProgressStyle
import ir.vandad.upgrade.data.model.RecurrenceType
import ir.vandad.upgrade.data.model.TaskRecurrence
import ir.vandad.upgrade.data.model.weekdaysToMask
import ir.vandad.upgrade.util.toEpochDayLong
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Test-only sample data. Not used by the app.
 *
 * Project 1 has 5 active tasks: 3 done and 2 open (60%).
 * Stage 10 has 2 tasks (1 done), stage 11 has 2 tasks (1 done),
 * and one done task has no stage. A soft-deleted task must be ignored.
 */
object SampleData {
    const val NOW = 1_766_500_000_000L
    const val PROJECT_MATH = 1L
    const val PROJECT_ARCHIVED = 2L
    const val STAGE_ONE = 10L
    const val STAGE_TWO = 11L

    val today: LocalDate = LocalDate.of(2026, 12, 24)

    fun projects(): List<ProjectEntity> = listOf(
        ProjectEntity(
            id = PROJECT_MATH,
            title = "ریاضی",
            description = "درس ریاضی ترم",
            colorArgb = 0xFF58A6FF,
            icon = "calculate",
            sortOrder = 0,
            progressStyle = ProgressStyle.CIRCLE,
            createdAt = NOW,
            updatedAt = NOW,
        ),
        ProjectEntity(
            id = PROJECT_ARCHIVED,
            title = "زبان انگلیسی",
            description = "پروژه آرشیوشده",
            colorArgb = 0xFF3FB950,
            icon = "translate",
            isArchived = true,
            sortOrder = 1,
            progressStyle = ProgressStyle.LINEAR,
            createdAt = NOW,
            updatedAt = NOW,
        ),
    )

    fun stages(): List<StageEntity> = listOf(
        StageEntity(
            id = STAGE_ONE,
            projectId = PROJECT_MATH,
            title = "فصل اول",
            sortOrder = 0,
            createdAt = NOW,
            updatedAt = NOW,
        ),
        StageEntity(
            id = STAGE_TWO,
            projectId = PROJECT_MATH,
            title = "فصل دوم",
            sortOrder = 1,
            createdAt = NOW,
            updatedAt = NOW,
        ),
        StageEntity(
            id = 12L,
            projectId = PROJECT_ARCHIVED,
            title = "مرحله حذف‌شده",
            sortOrder = 0,
            createdAt = NOW,
            updatedAt = NOW,
            deletedAt = NOW,
        ),
    )

    fun tasks(): List<TaskEntity> = listOf(
        task(101, "مطالعه مشتق", STAGE_ONE, PROJECT_MATH, done = true),
        task(102, "حل تمرین مشتق", STAGE_ONE, PROJECT_MATH, done = false),
        task(103, "مطالعه انتگرال", STAGE_TWO, PROJECT_MATH, done = true),
        task(104, "حل تمرین انتگرال", STAGE_TWO, PROJECT_MATH, done = false),
        task(105, "مرور فرمول‌ها", null, PROJECT_MATH, done = true),
        task(106, "تسک حذف‌شده", STAGE_ONE, PROJECT_MATH, done = true, deletedAt = NOW),
        TaskEntity(
            id = 201,
            title = "کلاس هفتگی زبان",
            priority = Priority.HIGH,
            projectId = PROJECT_ARCHIVED,
            dueDateEpochDay = today.toEpochDayLong(),
            reminderAtMillis = NOW,
            recurrence = TaskRecurrence(
                type = RecurrenceType.WEEKLY_DAYS,
                weekdaysMask = weekdaysToMask(setOf(DayOfWeek.SATURDAY, DayOfWeek.MONDAY)),
                endEpochDay = LocalDate.of(2027, 3, 20).toEpochDay(),
            ),
            createdAt = NOW,
            updatedAt = NOW,
        ),
        TaskEntity(
            id = 202,
            title = "تسک بدون تاریخ و پروژه",
            priority = Priority.LOW,
            createdAt = NOW,
            updatedAt = NOW,
        ),
    )

    fun dailyNotes(): List<DailyNoteEntity> = listOf(
        DailyNoteEntity(
            id = 1,
            dateEpochDay = today.toEpochDay(),
            contentMarkdown = "# امروز\n- مرور فصل اول\n- حل تمرین",
            createdAt = NOW,
            updatedAt = NOW,
        ),
    )

    fun attachments(): List<AttachmentEntity> = listOf(
        AttachmentEntity(
            id = 1,
            filePath = "attachments/notes/1/photo.jpg",
            type = AttachmentType.IMAGE,
            name = "photo.jpg",
            sizeBytes = 2048,
            mimeType = "image/jpeg",
            dailyNoteId = 1,
            createdAt = NOW,
            updatedAt = NOW,
        ),
        AttachmentEntity(
            id = 2,
            filePath = "attachments/tasks/101/report.pdf",
            type = AttachmentType.FILE,
            name = "report.pdf",
            sizeBytes = 4096,
            mimeType = "application/pdf",
            taskId = 101,
            createdAt = NOW,
            updatedAt = NOW,
        ),
    )

    fun activityEntries(): List<ActivityEntryEntity> = listOf(
        ActivityEntryEntity(id = 1, dateEpochDay = today.toEpochDay(), completedCount = 3, createdAt = NOW, updatedAt = NOW),
        ActivityEntryEntity(id = 2, dateEpochDay = today.minusDays(1).toEpochDay(), completedCount = 1, createdAt = NOW, updatedAt = NOW),
    )

    private fun task(
        id: Long,
        title: String,
        stageId: Long?,
        projectId: Long?,
        done: Boolean,
        deletedAt: Long? = null,
    ) = TaskEntity(
        id = id,
        title = title,
        priority = Priority.MEDIUM,
        isCompleted = done,
        completedAtMillis = if (done) NOW else null,
        projectId = projectId,
        stageId = stageId,
        dueDateEpochDay = today.toEpochDayLong(),
        createdAt = NOW,
        updatedAt = NOW,
        deletedAt = deletedAt,
    )
}
