package ir.vandad.upgrade.data

import androidx.room.Room
import ir.vandad.upgrade.data.local.UpgradeDatabase
import ir.vandad.upgrade.data.local.entity.AttachmentEntity
import ir.vandad.upgrade.data.local.entity.DailyNoteEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.AttachmentType
import ir.vandad.upgrade.data.model.Priority
import ir.vandad.upgrade.data.repository.SearchRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Room SQL search tests for tasks and notes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SearchRepositoryTest {

    private lateinit var database: UpgradeDatabase
    private lateinit var search: SearchRepository
    private var clock = 1_000L
    private val day1 = LocalDate.of(2026, 12, 22).toEpochDay()
    private val day2 = LocalDate.of(2026, 12, 23).toEpochDay()

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), UpgradeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        search = SearchRepository(database.taskDao(), database.dailyNoteDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun addTask(
        title: String,
        description: String = "",
        report: String? = null,
        completed: Boolean = false,
    ): Long = database.taskDao().insert(
        TaskEntity(
            title = title,
            description = description,
            report = report,
            isCompleted = completed,
            priority = Priority.MEDIUM,
            dueDateEpochDay = day1,
            createdAt = clock++,
            updatedAt = clock++,
        ),
    )

    private suspend fun addNote(epochDay: Long, markdown: String, attachmentNames: List<String> = emptyList()): Long {
        val noteId = database.dailyNoteDao().insert(
            DailyNoteEntity(
                dateEpochDay = epochDay,
                contentMarkdown = markdown,
                createdAt = clock++,
                updatedAt = clock++,
            ),
        )
        attachmentNames.forEach { name ->
            database.attachmentDao().insert(
                AttachmentEntity(
                    filePath = "attachments/$noteId/$name",
                    type = AttachmentType.FILE,
                    name = name,
                    sizeBytes = 10,
                    dailyNoteId = noteId,
                    createdAt = clock++,
                    updatedAt = clock++,
                ),
            )
        }
        return noteId
    }

    @Test
    fun searchesTaskTitleDescriptionAndReport() = runBlocking {
        val titleId = addTask("مطالعه مشتق")
        val descriptionId = addTask("حل تمرین", description = "تمرین‌های فصل دوم")
        val reportId = addTask("مرور فرمول‌ها", report = "گزارش کامل انتگرال")
        addTask("خرید نان")

        assertEquals(listOf(titleId), search.searchTasks("مشتق", false).map { it.id })
        assertEquals(listOf(descriptionId), search.searchTasks("فصل دوم", false).map { it.id })
        assertEquals(listOf(reportId), search.searchTasks("گزارش کامل", false).map { it.id })
    }

    @Test
    fun searchesAreCaseInsensitiveForLatin() = runBlocking {
        val id = addTask("Android Kotlin")
        assertEquals(listOf(id), search.searchTasks("kotlin", false).map { it.id })
        assertEquals(listOf(id), search.searchTasks("ANDROID", false).map { it.id })
    }

    @Test
    fun normalizesArabicLettersAndHalfSpace() = runBlocking {
        // Title has Persian ی and a half-space (ZWNJ).
        val persianId = addTask("حل تمرین‌های ریاضی")
        // Query uses Arabic ي and no half-space.
        assertEquals(listOf(persianId), search.searchTasks("رياضي", false).map { it.id })
        assertEquals(listOf(persianId), search.searchTasks("تمرینهای", false).map { it.id })

        // Title uses Arabic ي and ك, query uses Persian letters.
        val arabicId = addTask("نكته‌هاي رياضي")
        assertEquals(setOf(persianId, arabicId), search.searchTasks("ریاضی", false).map { it.id }.toSet())
    }

    @Test
    fun openOnlyFilterHidesCompletedTasks() = runBlocking {
        val openId = addTask("مطالعه مشتق", completed = false)
        val doneId = addTask("حل تمرین مشتق", completed = true)

        assertEquals(
            setOf(openId, doneId),
            search.searchTasks("مشتق", openOnly = false).map { it.id }.toSet(),
        )
        assertEquals(listOf(openId), search.searchTasks("مشتق", openOnly = true).map { it.id })
    }

    @Test
    fun searchesNoteTextAndAttachmentNames() = runBlocking {
        val noteId = addNote(day1, "# مرور فصل اول\nامروز مشتق خواندم", listOf("جزوه انتگرال.pdf"))
        addNote(day2, "یادداشت خرید")

        val byText = search.searchNotes("مشتق")
        assertEquals(1, byText.size)
        assertEquals(noteId, byText.single().note.id)

        val byAttachment = search.searchNotes("جزوه")
        assertEquals(1, byAttachment.size)
        assertEquals(noteId, byAttachment.single().note.id)
        assertTrue(byAttachment.single().matchedAttachments.orEmpty().contains("جزوه انتگرال.pdf"))

        // Attachment name with Arabic letters matches a Persian query too.
        assertEquals(noteId, search.searchNotes("انتگرال").single().note.id)
    }

    @Test
    fun notesAreOrderedNewestFirstAndLimitedTo50() = runBlocking {
        repeat(55) { index ->
            addNote(day1 - index, "مورد مشترک شماره $index")
        }
        val results = search.searchNotes("مشترک")
        assertEquals(50, results.size)
        assertTrue(results.zipWithNext().all { (a, b) -> a.note.dateEpochDay > b.note.dateEpochDay })
    }

    @Test
    fun blankQueryAndNoMatchReturnEmpty() = runBlocking {
        addTask("مطالعه مشتق")
        addNote(day1, "نوت امروز")
        assertTrue(search.searchTasks("   ", false).isEmpty())
        assertTrue(search.searchNotes("") .isEmpty())
        assertTrue(search.searchTasks("وجود ندارد", false).isEmpty())
        assertTrue(search.searchNotes("وجود ندارد").isEmpty())
    }

    @Test
    fun wildcardCharactersAreMatchedLiterally() = runBlocking {
        val percentId = addTask("پیشرفت 100% کامل")
        addTask("پیشرفت 1000 کامل")
        val underscoreId = addTask("نام_فایل")

        assertEquals(listOf(percentId), search.searchTasks("100%", false).map { it.id })
        assertEquals(listOf(underscoreId), search.searchTasks("نام_فایل", false).map { it.id })
        assertTrue(search.searchTasks("نامXفایل", false).isEmpty())
    }
}
