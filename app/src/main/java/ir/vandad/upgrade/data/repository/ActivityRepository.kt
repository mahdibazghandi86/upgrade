package ir.vandad.upgrade.data.repository

import ir.vandad.upgrade.data.local.dao.ActivityDao
import ir.vandad.upgrade.data.local.entity.ActivityEntryEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Daily completed-task counts for the GitHub-style activity grid. */
class ActivityRepository(
    private val activityDao: ActivityDao,
) {
    fun observeAll(): Flow<List<ActivityEntryEntity>> = activityDao.observeAll()

    fun observeRange(start: LocalDate, end: LocalDate): Flow<List<ActivityEntryEntity>> =
        activityDao.observeRange(start.toEpochDay(), end.toEpochDay())
}
