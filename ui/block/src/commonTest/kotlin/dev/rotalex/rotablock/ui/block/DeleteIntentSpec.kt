package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class DeleteIntentSpec : StringSpec({
    val block = BlockId("root")
    "withNothingFocusedTheKeyBelongsToTheHost" {
        deleteIntent(null) shouldBe DeleteIntent.None
    }
    "aFieldKeepsTheKeyForItsOwnText" {
        deleteIntent(BlockFocus.Field(block, 1)) shouldBe DeleteIntent.None
    }
    "anEmptySlotHasNothingToDelete" {
        deleteIntent(BlockFocus.Slot(block, 0)) shouldBe DeleteIntent.None
    }
    "aBlockIsDeleted" {
        deleteIntent(BlockFocus.Block(block)) shouldBe DeleteIntent.DeleteBlock(block)
    }
})
