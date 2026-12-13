package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class EscapeIntentSpec : StringSpec({
    "anOpenFieldRevertsBeforeAnythingElse" {
        escapeIntent(BlockFocus.Field(BlockId("key"), 1), hasSelection = true) shouldBe EscapeIntent.RevertField
    }
    "aBlockClearsTheSelectionItHas" {
        escapeIntent(BlockFocus.Block(BlockId("member")), hasSelection = true) shouldBe EscapeIntent.ClearSelection
    }
    "aBlockWithoutASelectionOnlyClearsFocus" {
        escapeIntent(BlockFocus.Block(BlockId("member")), hasSelection = false) shouldBe EscapeIntent.ClearFocus
    }
    "anEmptySlotClearsFocusEvenWhenSomethingIsSelected" {
        escapeIntent(BlockFocus.Slot(BlockId("member"), 0), hasSelection = true) shouldBe EscapeIntent.ClearFocus
    }
    "aFieldOwnsSelectAll" {
        selectAllIntent(BlockFocus.Field(BlockId("key"), 1)) shouldBe SelectAllIntent.None
    }
    "aBlockSelectsTheDocument" {
        selectAllIntent(BlockFocus.Block(BlockId("member"))) shouldBe SelectAllIntent.SelectDocument
        selectAllIntent(null) shouldBe SelectAllIntent.SelectDocument
    }
    "anEmptySlotSelectsTheDocument" {
        selectAllIntent(BlockFocus.Slot(BlockId("member"), 0)) shouldBe SelectAllIntent.SelectDocument
    }
})
