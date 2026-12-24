package ir.vandad.upgrade.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StageOrderingTest {
    private val ids = listOf(10L, 11L, 12L)

    @Test
    fun moveUpSwapsWithPrevious() {
        assertEquals(listOf(11L, 10L, 12L), reorderStages(ids, 11L, moveUp = true))
    }

    @Test
    fun moveDownSwapsWithNext() {
        assertEquals(listOf(10L, 12L, 11L), reorderStages(ids, 11L, moveUp = false))
    }

    @Test
    fun firstStageCannotMoveUp() {
        assertEquals(ids, reorderStages(ids, 10L, moveUp = true))
    }

    @Test
    fun lastStageCannotMoveDown() {
        assertEquals(ids, reorderStages(ids, 12L, moveUp = false))
    }

    @Test
    fun unknownStageLeavesOrderUnchanged() {
        assertEquals(ids, reorderStages(ids, 99L, moveUp = true))
    }
}
