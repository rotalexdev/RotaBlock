package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId

import kotlin.test.Test
import kotlin.test.assertEquals

class UndoIntentTest {
    @Test
    fun anOpenFieldOwnsTheShortcut() {
        assertEquals(UndoIntent.None, undoIntent(BlockFocus.Field(BlockId("key"), 1), redo = false))
        assertEquals(UndoIntent.None, undoIntent(BlockFocus.Field(BlockId("key"), 1), redo = true))
    }

    @Test
    fun aFocusedBlockUndoesTheLastInteraction() {
        assertEquals(UndoIntent.Undo, undoIntent(BlockFocus.Block(BlockId("member")), redo = false))
    }

    @Test
    fun aFocusedBlockRedoesWithTheShiftedShortcut() {
        assertEquals(UndoIntent.Redo, undoIntent(BlockFocus.Block(BlockId("member")), redo = true))
    }

    @Test
    fun anEmptySlotUndoesLikeABlock() {
        assertEquals(UndoIntent.Undo, undoIntent(BlockFocus.Slot(BlockId("member"), 0), redo = false))
        assertEquals(UndoIntent.Undo, undoIntent(null, redo = false))
    }
}
