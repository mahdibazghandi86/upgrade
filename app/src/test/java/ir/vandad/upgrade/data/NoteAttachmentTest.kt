package ir.vandad.upgrade.data

import androidx.room.Room
import ir.vandad.upgrade.data.local.UpgradeDatabase
import ir.vandad.upgrade.data.model.AttachmentType
import ir.vandad.upgrade.data.repository.AttachmentRepository
import ir.vandad.upgrade.data.repository.AttachmentStore
import ir.vandad.upgrade.data.repository.NoteRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File
import java.time.LocalDate

/** Room + file tests for daily notes and attachments. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NoteAttachmentTest {

    private var clock = 1_000L
    private val today = LocalDate.of(2026, 12, 24)
    private val tomorrow = LocalDate.of(2026, 12, 25)
    private lateinit var database: UpgradeDatabase
    private lateinit var filesDir: File
    private lateinit var notes: NoteRepository
    private lateinit var attachments: AttachmentRepository
    private lateinit var store: AttachmentStore

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), UpgradeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        filesDir = File(RuntimeEnvironment.getApplication().cacheDir, "note-test-files").apply {
            deleteRecursively()
            mkdirs()
        }
        store = AttachmentStore(filesDir)
        attachments = AttachmentRepository(database.attachmentDao(), filesDir = filesDir, now = { clock })
        notes = NoteRepository(
            noteDao = database.dailyNoteDao(),
            attachmentDao = database.attachmentDao(),
            filesDir = filesDir,
            now = { clock },
        )
    }

    @After
    fun tearDown() {
        database.close()
        filesDir.deleteRecursively()
    }

    @Test
    fun createNoteThenEditKeepsSameIdAndUpdatesTime() = runBlocking {
        val id = notes.saveNote(today, "# تیتر\nمتن اول")!!
        val created = notes.getByDate(today)!!
        assertEquals(id, created.id)
        assertEquals("# تیتر\nمتن اول", created.contentMarkdown)
        assertEquals(1_000L, created.createdAt)
        assertEquals(1_000L, created.updatedAt)

        clock = 5_000L
        val sameId = notes.saveNote(today, "# تیتر\nمتن ویرایش‌شده")!!
        val edited = notes.getByDate(today)!!
        assertEquals(id, sameId)
        assertEquals("# تیتر\nمتن ویرایش‌شده", edited.contentMarkdown)
        assertEquals(1_000L, edited.createdAt)
        assertEquals(5_000L, edited.updatedAt)
    }

    @Test
    fun savingSameTextDoesNotChangeEditTime() = runBlocking {
        notes.saveNote(today, "متن")
        clock = 9_000L
        notes.saveNote(today, "متن")
        assertEquals(1_000L, notes.getByDate(today)!!.updatedAt)
    }

    @Test
    fun emptyTextDeletesTheNote() = runBlocking {
        notes.saveNote(today, "نوت امروز")
        notes.saveNote(tomorrow, "نوت فردا")
        assertEquals(2, notes.observeAll().first().size)

        clock = 7_000L
        val result = notes.saveNote(today, "   ")
        assertNull(result)
        assertNull(notes.getByDate(today))
        assertEquals(listOf(tomorrow.toEpochDay()), notes.observeAll().first().map { it.dateEpochDay })

        // Saving empty for a day without a note does nothing and returns null.
        assertNull(notes.saveNote(today, ""))
    }

    @Test
    fun noteWithAttachmentIsKeptWhenTextIsEmptied() = runBlocking {
        val noteId = notes.saveNote(today, "متن")!!
        val stored = store.copyFromStream(noteId, "photo.txt", ByteArrayInputStream("hello".toByteArray()))
        attachments.addAttachment(stored.relativePath, AttachmentType.FILE, "photo.txt", stored.sizeBytes, "text/plain", dailyNoteId = noteId)

        clock = 8_000L
        val result = notes.saveNote(today, "")
        assertEquals(noteId, result)
        val kept = notes.getByDate(today)
        assertNotNull(kept)
        assertEquals("", kept!!.contentMarkdown)
        assertEquals(1, attachments.observeByNote(noteId).first().size)
    }

    @Test
    fun deletingAttachmentRemovesRowAndCopiedFile() = runBlocking {
        val noteId = notes.saveNote(today, "نوت")!!
        val stored = store.copyFromStream(noteId, "report.pdf", ByteArrayInputStream(ByteArray(2048) { 7 }))
        assertEquals("attachments/$noteId/report.pdf", stored.relativePath)
        assertEquals(2048L, stored.sizeBytes)

        val attachmentId = attachments.addAttachment(
            filePath = stored.relativePath,
            type = AttachmentType.FILE,
            name = "report.pdf",
            sizeBytes = stored.sizeBytes,
            mimeType = "application/pdf",
            dailyNoteId = noteId,
        )
        val copiedFile = File(filesDir, stored.relativePath)
        assertTrue("copied file must exist in app storage", copiedFile.exists())
        assertEquals(1, attachments.observeByNote(noteId).first().size)

        assertTrue(attachments.deleteAttachment(attachmentId))

        assertTrue(attachments.observeByNote(noteId).first().isEmpty())
        assertNull(database.attachmentDao().getById(attachmentId))
        assertFalse("copied file must be removed", copiedFile.exists())
        assertFalse(attachments.deleteAttachment(attachmentId))
    }

    @Test
    fun copyingSameNameTwiceKeepsBothFiles() = runBlocking {
        val noteId = notes.ensureNote(today)
        val first = store.copyFromStream(noteId, "image.png", ByteArrayInputStream(byteArrayOf(1)))
        val second = store.copyFromStream(noteId, "image.png", ByteArrayInputStream(byteArrayOf(2)))
        assertNotEquals(first.relativePath, second.relativePath)
        assertTrue(second.relativePath.startsWith("attachments/$noteId/"))
        assertTrue(File(filesDir, first.relativePath).exists())
        assertTrue(File(filesDir, second.relativePath).exists())
    }

    @Test
    fun deletingNoteAttachmentsRemovesRowsAndFiles() = runBlocking {
        val noteId = notes.saveNote(today, "نوت")!!
        val stored = store.copyFromStream(noteId, "doc.txt", ByteArrayInputStream("abc".toByteArray()))
        attachments.addAttachment(stored.relativePath, AttachmentType.FILE, "doc.txt", stored.sizeBytes, "text/plain", dailyNoteId = noteId)
        assertTrue(File(filesDir, stored.relativePath).exists())

        notes.deleteNoteAttachments(noteId)

        assertTrue(attachments.observeByNote(noteId).first().isEmpty())
        assertFalse(File(filesDir, stored.relativePath).exists())
    }

    @Test
    fun ensureNoteCreatesOneNotePerDay() = runBlocking {
        val first = notes.ensureNote(today)
        val second = notes.ensureNote(today)
        assertEquals(first, second)
        assertEquals(1, notes.observeAll().first().size)
    }
}
