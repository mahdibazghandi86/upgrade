package ir.vandad.upgrade.domain

import ir.vandad.upgrade.data.local.entity.StageEntity
import ir.vandad.upgrade.data.local.entity.TaskEntity
import kotlin.math.roundToInt

/** Progress of one stage: completed tasks divided by all tasks in the stage. */
data class StageProgress(
    val stageId: Long,
    val title: String,
    val totalTasks: Int,
    val completedTasks: Int,
) {
    val fraction: Float
        get() = if (totalTasks == 0) 0f else completedTasks.toFloat() / totalTasks

    val percent: Int
        get() = (fraction * 100).roundToInt()
}

/**
 * Progress of a project. All active tasks of the project count, including tasks
 * that belong to a stage. Deleted tasks are ignored.
 */
data class ProjectProgress(
    val projectId: Long,
    val totalTasks: Int,
    val completedTasks: Int,
    val stages: List<StageProgress>,
) {
    val fraction: Float
        get() = if (totalTasks == 0) 0f else completedTasks.toFloat() / totalTasks

    val percent: Int
        get() = (fraction * 100).roundToInt()
}

object ProjectProgressCalculator {
    fun calculate(
        projectId: Long,
        stages: List<StageEntity>,
        tasks: List<TaskEntity>,
    ): ProjectProgress {
        val activeTasks = tasks.filter { it.projectId == projectId && it.deletedAt == null }
        val activeStages = stages.filter { it.projectId == projectId && it.deletedAt == null }

        val stageProgress = activeStages.map { stage ->
            val stageTasks = activeTasks.filter { it.stageId == stage.id }
            StageProgress(
                stageId = stage.id,
                title = stage.title,
                totalTasks = stageTasks.size,
                completedTasks = stageTasks.count { it.isCompleted },
            )
        }

        return ProjectProgress(
            projectId = projectId,
            totalTasks = activeTasks.size,
            completedTasks = activeTasks.count { it.isCompleted },
            stages = stageProgress,
        )
    }
}
