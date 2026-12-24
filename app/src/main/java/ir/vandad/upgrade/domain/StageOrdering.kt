package ir.vandad.upgrade.domain

/**
 * Returns the stage ids after moving [stageId] one place up or down.
 * Returns the same list when the move is not possible.
 */
fun reorderStages(stageIds: List<Long>, stageId: Long, moveUp: Boolean): List<Long> {
    val index = stageIds.indexOf(stageId)
    if (index < 0) return stageIds
    val target = if (moveUp) index - 1 else index + 1
    if (target !in stageIds.indices) return stageIds
    val result = stageIds.toMutableList()
    val moved = result[index]
    result[index] = result[target]
    result[target] = moved
    return result
}
