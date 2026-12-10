package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.SlotRef
import kotlin.test.Test
import kotlin.test.assertEquals

class KotlinCommentOwnershipTest {
    private fun propertyNamed(fixture: KotlinFixture, name: String): BlockNode =
        fixture.topLevel.single { block ->
            fixture.text.substring(block.range.start, block.range.end).contains(name)
        }

    @Test
    fun deletingAPropertyRemovesItsLeadingComment() {
        val fixture = KotlinFixture("val a = 1\n$marker\nval b = 2\n")

        val result = fixture.apply(BlockEdit.Delete(BlockRef(propertyNamed(fixture, "val b").id)))

        assertEquals("val a = 1\n", result)
    }

    @Test
    fun movingAPropertyMovesItsLeadingComment() {
        val fixture = KotlinFixture("val a = 1\n$marker\nval b = 2\n")

        val result = fixture.apply(
            BlockEdit.Move(
                BlockRef(propertyNamed(fixture, "val b").id),
                SlotRef(BlockRef(fixture.tree.root.id), 0, 0),
            ),
        )

        assertEquals("$marker\nval b = 2\nval a = 1\n", result)
    }

    private companion object {
        val marker: String = "/" + "/ about b"
    }
}
