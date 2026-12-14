package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.ui.block.BlockFocus
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class EditorStoreScratchSpec : StringSpec({
    fun document(tree: BlockTree): BlockNode =
        tree.root.slots.flatMap { slot -> slot.children }.single()

    fun elements(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }
    "parkingABlockRemovesItFromTheDocument" {
        val store = EditorStore("[1, 2, 3]")
        val first = elements(store.snapshot.tree).first()

        store.parkBlock(first.id)

        store.snapshot.text shouldBe "[2, 3]"
        store.scratchBlocks shouldBe listOf("1")
    }
    "parkingIsOneUndoStep" {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()

        store.parkBlock(first.id)
        store.undo()

        store.snapshot.text shouldBe "[1, 2]"
    }
    "insertingParkedBlockAfterTheFocusRestoresIt" {
        val store = EditorStore("[1, 2, 3]")
        store.parkBlock(elements(store.snapshot.tree).first().id)
        store.focusOn(BlockFocus.Block(elements(store.snapshot.tree).first().id))

        store.insertFromScratch(0)

        store.snapshot.text shouldBe "[2, 1, 3]"
        (store.scratchBlocks.isEmpty()) shouldBe true
    }
    "insertingParkedBlockWithoutFocusAppendsItToTheDocument" {
        val store = EditorStore("[1, 2, 3]")
        store.parkBlock(elements(store.snapshot.tree).first().id)
        store.focusOn(null)

        store.insertFromScratch(0)

        store.snapshot.text shouldBe "[2, 3, 1]"
        (store.scratchBlocks.isEmpty()) shouldBe true
    }
    "insertingParkedBlockIsOneUndoStep" {
        val store = EditorStore("[1, 2, 3]")
        store.parkBlock(elements(store.snapshot.tree).first().id)
        store.focusOn(BlockFocus.Block(elements(store.snapshot.tree).first().id))
        store.insertFromScratch(0)
        store.undo()

        store.snapshot.text shouldBe "[2, 3]"
    }
    "insertingParkedBlockWhereTheFocusSlotCannotHoldItDoesNothing" {
        val store = EditorStore("{\"a\": 1, \"b\": 2}")
        store.parkBlock(elements(store.snapshot.tree).first().id)
        val afterParking = store.snapshot.text
        val member = elements(store.snapshot.tree).first()
        val value = member.slots.flatMap { slot -> slot.children }.first()
        store.focusOn(BlockFocus.Block(value.id))

        (store.canInsertFromScratch(0)) shouldBe false
        store.insertFromScratch(0)

        store.snapshot.text shouldBe afterParking
        store.scratchBlocks.size shouldBe 1
    }
    "insertingOutOfBoundsDoesNothing" {
        val store = EditorStore("[1, 2]")
        store.parkBlock(elements(store.snapshot.tree).first().id)
        val afterParking = store.snapshot.text

        store.insertFromScratch(4)

        store.snapshot.text shouldBe afterParking
        store.scratchBlocks shouldBe listOf("1")
    }
    "takingFromScratchRemovesOnlyThatEntry" {
        val store = EditorStore("[1, 2, 3]")
        store.parkBlock(elements(store.snapshot.tree)[0].id)
        store.parkBlock(elements(store.snapshot.tree)[0].id)

        store.takeFromScratch(0)

        store.scratchBlocks shouldBe listOf("2")
        store.snapshot.text shouldBe "[3]"
    }
    "takingOutOfBoundsDoesNothing" {
        val store = EditorStore("[1]")

        store.takeFromScratch(4)

        (store.scratchBlocks.isEmpty()) shouldBe true
        store.snapshot.text shouldBe "[1]"
    }
    "replacingAParkedBlockUpdatesItsTextAndCategory" {
        val store = EditorStore("[1, 2]")
        store.parkBlock(elements(store.snapshot.tree).first().id)

        store.replaceParked(0, "9", SlotCategory.EXPRESSION)

        store.scratchBlocks shouldBe listOf("9")
        store.parkedCategory(0) shouldBe SlotCategory.EXPRESSION
        store.snapshot.text shouldBe "[2]"
    }
    "replacingOutOfBoundsDoesNothing" {
        val store = EditorStore("[1, 2]")
        store.parkBlock(elements(store.snapshot.tree).first().id)

        store.replaceParked(4, "9", SlotCategory.EXPRESSION)

        store.scratchBlocks shouldBe listOf("1")
    }
    "restoringScratchSeedsTheLane" {
        val store = EditorStore("[1, 2]")

        store.restoreScratch(
            listOf(
                ParkedEntry("7", SlotCategory.EXPRESSION),
                ParkedEntry("8", SlotCategory.EXPRESSION),
            ),
        )

        store.scratchBlocks shouldBe listOf("7", "8")
        store.parkedEntries.map { entry -> entry.category } shouldBe
            listOf(SlotCategory.EXPRESSION, SlotCategory.EXPRESSION)
        store.snapshot.text shouldBe "[1, 2]"
    }
})
