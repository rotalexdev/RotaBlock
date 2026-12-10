package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import kotlin.test.Test
import kotlin.test.assertEquals

class EscapeIntentTest {
    @Test
    fun anOpenFieldRevertsBeforeAnythingElse() {
        assertEquals(
            EscapeIntent.RevertField,
            escapeIntent(BlockFocus.Field(BlockId("key"), 1), hasSelection = true),
        )
    }

    @Test
    fun aBlockClearsTheSelectionItHas() {
        assertEquals(
            EscapeIntent.ClearSelection,
            escapeIntent(BlockFocus.Block(BlockId("member")), hasSelection = true),
        )
    }

    @Test
    fun aBlockWithoutASelectionOnlyClearsFocus() {
        assertEquals(EscapeIntent.ClearFocus, escapeIntent(BlockFocus.Block(BlockId("member")), hasSelection = false))
    }

    @Test
    fun anEmptySlotClearsFocusEvenWhenSomethingIsSelected() {
        assertEquals(
            EscapeIntent.ClearFocus,
            escapeIntent(BlockFocus.Slot(BlockId("member"), 0), hasSelection = true),
        )
    }

    @Test
    fun aFieldOwnsSelectAll() {
        assertEquals(SelectAllIntent.None, selectAllIntent(BlockFocus.Field(BlockId("key"), 1)))
    }

    @Test
    fun aBlockSelectsTheDocument() {
        assertEquals(SelectAllIntent.SelectDocument, selectAllIntent(BlockFocus.Block(BlockId("member"))))
        assertEquals(SelectAllIntent.SelectDocument, selectAllIntent(null))
    }

    @Test
    fun anEmptySlotSelectsTheDocument() {
        assertEquals(SelectAllIntent.SelectDocument, selectAllIntent(BlockFocus.Slot(BlockId("member"), 0)))
    }
}
