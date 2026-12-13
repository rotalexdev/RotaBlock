package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class EnterIntentSpec : StringSpec({
    val block = BlockId("root")
    "withNothingFocusedTheKeyBelongsToTheHost" {
        enterIntent(null) shouldBe EnterIntent.None
    }
    "onAFieldItCommitsAndStays" {
        enterIntent(BlockFocus.Field(block, 1)) shouldBe EnterIntent.Commit
    }
    "onABlockItAsksForASiblingAfter" {
        enterIntent(BlockFocus.Block(block)) shouldBe EnterIntent.InsertAfter(block)
    }
    "onAnEmptySlotItAsksForAChild" {
        enterIntent(BlockFocus.Slot(block, 2)) shouldBe EnterIntent.InsertInto(block, 2)
    }
})
