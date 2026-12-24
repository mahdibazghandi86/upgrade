package ir.vandad.upgrade.domain

import ir.vandad.upgrade.SampleData
import ir.vandad.upgrade.data.local.entity.ProjectEntity
import ir.vandad.upgrade.data.local.entity.StageEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import ir.vandad.upgrade.data.model.Priority
import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectProgressTest {

    @Test
    fun sampleProjectProgressIsSixtyPercent() {
        val progress = ProjectProgressCalculator.calculate(
            projectId = SampleData.PROJECT_MATH,
            stages = SampleData.stages(),
            tasks = SampleData.tasks(),
        )

        assertEquals(5, progress.totalTasks)
        assertEquals(3, progress.completedTasks)
        assertEquals(60, progress.percent)
        assertEquals(0.6f, progress.fraction, 0.0001f)
        assertEquals(2, progress.stages.size)
    }

    @Test
    fun progressIncludesStagesAndIgnoresDeletedTasks() {
        val progress = ProjectProgressCalculator.calculate(
            projectId = SampleData.PROJECT_MATH,
            stages = SampleData.stages(),
            tasks = SampleData.tasks(),
        )

        val stageOne = progress.stages.first { it.stageId == SampleData.STAGE_ONE }
        val stageTwo = progress.stages.first { it.stageId == SampleData.STAGE_TWO }
        assertEquals(2, stageOne.totalTasks)
        assertEquals(1, stageOne.completedTasks)
        assertEquals(50, stageOne.percent)
        assertEquals(2, stageTwo.totalTasks)
        assertEquals(1, stageTwo.completedTasks)
        assertEquals(50, stageTwo.percent)

        val stageTitles = progress.stages.map { it.title }
        assertEquals(listOf("فصل اول", "فصل دوم"), stageTitles)
    }

    @Test
    fun emptyProjectIsZeroPercent() {
        val project = ProjectEntity(id = 5, title = "خالی", createdAt = 0, updatedAt = 0)
        val progress = ProjectProgressCalculator.calculate(
            projectId = project.id,
            stages = emptyList(),
            tasks = emptyList(),
        )
        assertEquals(0, progress.totalTasks)
        assertEquals(0, progress.completedTasks)
        assertEquals(0, progress.percent)
        assertEquals(0f, progress.fraction, 0.0001f)
        assert(progress.stages.isEmpty())
    }

    @Test
    fun allDoneProjectIsHundredPercent() {
        val stage = StageEntity(id = 1, projectId = 7, title = "مرحله", createdAt = 0, updatedAt = 0)
        val tasks = listOf(
            TaskEntity(id = 1, title = "الف", projectId = 7, stageId = 1, isCompleted = true, createdAt = 0, updatedAt = 0),
            TaskEntity(id = 2, title = "ب", projectId = 7, stageId = 1, isCompleted = true, priority = Priority.HIGH, createdAt = 0, updatedAt = 0),
        )
        val progress = ProjectProgressCalculator.calculate(7, listOf(stage), tasks)
        assertEquals(100, progress.percent)
        assertEquals(100, progress.stages.single().percent)
    }

    @Test
    fun stageWithNoTasksIsZeroPercent() {
        val stage = StageEntity(id = 1, projectId = 7, title = "خالی", createdAt = 0, updatedAt = 0)
        val progress = ProjectProgressCalculator.calculate(7, listOf(stage), emptyList())
        assertEquals(0, progress.stages.single().totalTasks)
        assertEquals(0, progress.stages.single().percent)
    }

    @Test
    fun softDeletedStageIsExcluded() {
        val deletedStage = StageEntity(id = 1, projectId = 7, title = "حذف‌شده", createdAt = 0, updatedAt = 0, deletedAt = 5)
        val progress = ProjectProgressCalculator.calculate(7, listOf(deletedStage), emptyList())
        assert(progress.stages.isEmpty())
    }
}
