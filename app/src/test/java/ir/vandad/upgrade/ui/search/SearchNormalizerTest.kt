package ir.vandad.upgrade.ui.search

import ir.vandad.upgrade.data.local.entity.DailyNoteEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Pure logic tests for search normalization, highlighting and result states. */
class SearchNormalizerTest {

    @Test
    fun normalizesPersianAndArabicLettersAndHalfSpace() {
        assertEquals("رياضي".replace("ي", "ی"), SearchNormalizer.normalize("رياضي"))
        assertEquals("نکتهها", SearchNormalizer.normalize("نكته‌ها"))
        assertEquals("متن", SearchNormalizer.normalize("  متن  "))
        assertEquals("kotlin", SearchNormalizer.normalize("Kotlin"))
        assertEquals("", SearchNormalizer.normalize("‌  "))
    }

    @Test
    fun highlightRangeFindsQueryWithDifferentLetters() {
        val text = "امروز تمرین‌های ریاضی را حل کردم"
        // Query without half-space and with Arabic yeh.
        val range = SearchNormalizer.highlightRange(text, "رياضي")
        assertEquals("ریاضی", text.substring(range!!.first, range.last + 1))

        val halfSpaceRange = SearchNormalizer.highlightRange(text, "تمرینهای")
        assertEquals("تمرین‌های", text.substring(halfSpaceRange!!.first, halfSpaceRange.last + 1))

        assertNull(SearchNormalizer.highlightRange(text, "انتگرال"))
        assertNull(SearchNormalizer.highlightRange(text, "  "))
    }

    @Test
    fun escapesLikeWildcards() {
        assertEquals("100\\%", SearchNormalizer.escapeLike("100%"))
        assertEquals("a\\_b", SearchNormalizer.escapeLike("a_b"))
        assertEquals("a\\\\b", SearchNormalizer.escapeLike("a\\b"))
    }

    @Test
    fun noteSnippetPrefersLineWithQueryThenAttachmentName() {
        val note = DailyNoteEntity(
            id = 1,
            dateEpochDay = 20_000,
            contentMarkdown = "# مرور فصل اول\nامروز مشتق خواندم",
            createdAt = 0,
            updatedAt = 0,
        )
        assertEquals("امروز مشتق خواندم", noteSearchSnippet(note, null, "مشتق"))
        assertEquals("اتچ: جزوه انتگرال.pdf", noteSearchSnippet(note, "جزوه انتگرال.pdf", "جزوه"))
        assertEquals("# مرور فصل اول", noteSearchSnippet(note, null, "چیزی"))

        val emptyNote = note.copy(contentMarkdown = "")
        assertEquals("اتچ: عکس.png", noteSearchSnippet(emptyNote, "عکس.png", "عکس"))
        assertEquals("نوت بدون متن", noteSearchSnippet(emptyNote, null, "عکس"))
    }

    @Test
    fun stateKnowsInitialEmptySearchingAndEmptySections() {
        val initial = SearchUiState(query = "")
        assertFalse(initial.hasQuery)
        assertFalse(initial.isSearching)
        assertTrue(initial.isSectionEmpty(SearchFilter.ALL))

        val searching = SearchUiState(query = "مشتق", appliedQuery = "")
        assertTrue(searching.isSearching)

        val noResult = SearchUiState(query = "مشتق", appliedQuery = "مشتق")
        assertFalse(noResult.isSearching)
        assertTrue(noResult.isSectionEmpty(SearchFilter.TASKS))
        assertTrue(noResult.isSectionEmpty(SearchFilter.NOTES))

        val taskOnly = SearchUiState(
            query = "مشتق",
            appliedQuery = "مشتق",
            filter = SearchFilter.TASKS,
            tasks = listOf(TaskSearchItem(TaskEntity(id = 1, title = "مشتق", createdAt = 0, updatedAt = 0), "ریاضی")),
        )
        assertFalse(taskOnly.isSectionEmpty(SearchFilter.TASKS))
        assertTrue(taskOnly.isSectionEmpty(SearchFilter.NOTES))
        assertFalse(taskOnly.isSectionEmpty(SearchFilter.ALL))
    }

    @Test
    fun dateTitleIsJalali() {
        val date = LocalDate.of(2026, 12, 23)
        val title = date.searchDateTitle()
        assertTrue(title.contains("۱۴۰۵") && title.contains("دی") && title.contains("۲"))
    }
}
