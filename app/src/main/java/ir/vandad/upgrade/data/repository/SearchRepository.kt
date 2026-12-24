package ir.vandad.upgrade.data.repository

import ir.vandad.upgrade.data.local.dao.DailyNoteDao
import ir.vandad.upgrade.data.local.dao.NoteSearchRow
import ir.vandad.upgrade.data.local.dao.TaskDao
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.ui.search.SearchNormalizer

/** Full text search over tasks and notes using Room SQL queries. */
class SearchRepository(
    private val taskDao: TaskDao,
    private val noteDao: DailyNoteDao,
) {
    suspend fun searchTasks(rawQuery: String, openOnly: Boolean): List<TaskEntity> {
        val query = prepareQuery(rawQuery) ?: return emptyList()
        return taskDao.searchTasks(query, openOnly)
    }

    suspend fun searchNotes(rawQuery: String): List<NoteSearchRow> {
        val query = prepareQuery(rawQuery) ?: return emptyList()
        return noteDao.searchNotes(query)
    }

    private fun prepareQuery(rawQuery: String): String? {
        val normalized = SearchNormalizer.normalize(rawQuery)
        if (normalized.isEmpty()) return null
        return SearchNormalizer.escapeLike(normalized)
    }
}
