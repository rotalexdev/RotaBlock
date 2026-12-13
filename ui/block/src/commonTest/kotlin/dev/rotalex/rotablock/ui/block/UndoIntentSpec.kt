package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class UndoIntentSpec : StringSpec({
    "anOpenFieldOwnsTheShortcut" {
        undoIntent(BlockFocus.Field(BlockId("key"), 1), redo = false) shouldBe UndoIntent.None
        undoIntent(BlockFocus.Field(BlockId("key"), 1), redo = true) shouldBe UndoIntent.None
    }
    "aFocusedBlockUndoesTheLastInteraction" {
        undoIntent(BlockFocus.Block(BlockId("member")), redo = false) shouldBe UndoIntent.Undo
    }
    "aFocusedBlockRedoesWithTheShiftedShortcut" {
        undoIntent(BlockFocus.Block(BlockId("member")), redo = true) shouldBe UndoIntent.Redo
    }
    "anEmptySlotUndoesLikeABlock" {
        undoIntent(BlockFocus.Slot(BlockId("member"), 0), redo = false) shouldBe UndoIntent.Undo
        undoIntent(null, redo = false) shouldBe UndoIntent.Undo
    }
})
