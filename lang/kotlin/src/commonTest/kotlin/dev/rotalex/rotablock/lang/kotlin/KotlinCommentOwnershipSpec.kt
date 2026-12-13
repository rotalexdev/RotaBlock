package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.SlotRef
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class KotlinCommentOwnershipSpec : StringSpec({
    fun propertyNamed(fixture: KotlinFixture, name: String): BlockNode =
        fixture.topLevel.single { block ->
            fixture.text.substring(block.range.start, block.range.end).contains(name)
        }
    "deletingAPropertyRemovesItsLeadingComment" {
        val fixture = KotlinFixture("val a = 1\n$marker\nval b = 2\n")

        val result = fixture.apply(BlockEdit.Delete(BlockRef(propertyNamed(fixture, "val b").id)))

        result shouldBe "val a = 1\n"
    }
    "movingAPropertyMovesItsLeadingComment" {
        val fixture = KotlinFixture("val a = 1\n$marker\nval b = 2\n")

        val result = fixture.apply(
            BlockEdit.Move(
                BlockRef(propertyNamed(fixture, "val b").id),
                SlotRef(BlockRef(fixture.tree.root.id), 0, 0),
            ),
        )

        result shouldBe "$marker\nval b = 2\nval a = 1\n"
    }
}) {
    private companion object {
        val marker: String = "/" + "/ about b"
    }
}
