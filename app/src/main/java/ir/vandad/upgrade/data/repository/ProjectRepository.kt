package ir.vandad.upgrade.data.repository

import ir.vandad.upgrade.data.local.dao.ProjectDao
import ir.vandad.upgrade.data.local.dao.StageDao
import ir.vandad.upgrade.data.local.dao.TaskDao
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.local.entity.StageEntity
import ir.vandad.upgrade.data.model.ProgressStyle
import ir.vandad.upgrade.domain.ProjectProgress
import ir.vandad.upgrade.domain.ProjectProgressCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Projects, their stages, and project progress. */
class ProjectRepository(
    private val projectDao: ProjectDao,
    private val stageDao: StageDao,
    private val taskDao: TaskDao,
    private val now: () -> Long = System::currentTimeMillis,
) {
    fun observeProjects(): Flow<List<ProjectEntity>> = projectDao.observeAll()

    fun observeProjectsByArchived(archived: Boolean): Flow<List<ProjectEntity>> =
        projectDao.observeByArchived(archived)

    fun observeProject(id: Long): Flow<ProjectEntity?> = projectDao.observeById(id)

    suspend fun getProject(id: Long): ProjectEntity? = projectDao.getById(id)

    fun observeStages(projectId: Long): Flow<List<StageEntity>> = stageDao.observeByProject(projectId)

    fun observeAllStages(): Flow<List<StageEntity>> = stageDao.observeAll()

    fun observeProgress(projectId: Long): Flow<ProjectProgress> =
        combine(
            stageDao.observeByProject(projectId),
            taskDao.observeByProject(projectId),
        ) { stages, tasks ->
            ProjectProgressCalculator.calculate(projectId, stages, tasks)
        }

    suspend fun addProject(
        title: String,
        description: String = "",
        colorArgb: Long = 0xFF58A6FF,
        icon: String = "folder",
        progressStyle: ProgressStyle = ProgressStyle.CIRCLE,
        sortOrder: Int = 0,
    ): Long {
        val time = now()
        return projectDao.insert(
            ProjectEntity(
                title = title,
                description = description,
                colorArgb = colorArgb,
                icon = icon,
                progressStyle = progressStyle,
                sortOrder = sortOrder,
                createdAt = time,
                updatedAt = time,
            ),
        )
    }

    suspend fun updateProject(project: ProjectEntity) {
        projectDao.update(project.copy(updatedAt = now()))
    }

    suspend fun setArchived(projectId: Long, archived: Boolean) {
        projectDao.setArchived(projectId, archived, now())
    }

    suspend fun updateSortOrder(projectId: Long, sortOrder: Int) {
        projectDao.updateSortOrder(projectId, sortOrder, now())
    }

    suspend fun softDeleteProject(projectId: Long) {
        projectDao.softDelete(projectId, now())
    }

    suspend fun restoreProject(projectId: Long) {
        projectDao.restore(projectId, now())
    }

    suspend fun hardDeleteProject(projectId: Long) {
        projectDao.hardDelete(projectId)
    }

    suspend fun addStage(projectId: Long, title: String, sortOrder: Int = 0): Long {
        val time = now()
        return stageDao.insert(
            StageEntity(
                projectId = projectId,
                title = title,
                sortOrder = sortOrder,
                createdAt = time,
                updatedAt = time,
            ),
        )
    }

    suspend fun updateStage(stage: StageEntity) {
        stageDao.update(stage.copy(updatedAt = now()))
    }

    suspend fun updateStageSortOrder(stageId: Long, sortOrder: Int) {
        stageDao.updateSortOrder(stageId, sortOrder, now())
    }

    suspend fun softDeleteStage(stageId: Long) {
        stageDao.softDelete(stageId, now())
    }

    suspend fun restoreStage(stageId: Long) {
        stageDao.restore(stageId, now())
    }

    suspend fun hardDeleteStage(stageId: Long) {
        stageDao.hardDelete(stageId)
    }
}
