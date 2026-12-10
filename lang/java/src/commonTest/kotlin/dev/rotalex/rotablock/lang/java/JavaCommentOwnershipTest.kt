package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.SlotRef
import kotlin.test.Test
import kotlin.test.assertEquals

class JavaCommentOwnershipTest {
    private fun classBody(fixture: JavaFixture): BlockNode {
        val klass = fixture.topLevel.single()
        return klass.slots.flatMap { it.children }.single { it.kind == JavaKinds.CLASS_BODY }
    }

    private fun fieldNamed(fixture: JavaFixture, name: String): BlockNode =
        fixture.elements(classBody(fixture)).single { block ->
            fixture.text.substring(block.range.start, block.range.end).contains(name)
        }

    @Test
    fun deletingAFieldRemovesItsLeadingComment() {
        val fixture = JavaFixture("class C {\n    int a;\n    $marker\n    int b;\n}\n")

        val result = fixture.apply(BlockEdit.Delete(BlockRef(fieldNamed(fixture, "int b").id)))

        assertEquals("class C {\n    int a;\n}\n", result)
    }

    @Test
    fun movingAFieldMovesItsLeadingComment() {
        val fixture = JavaFixture("class C {\n    int a;\n    $marker\n    int b;\n}\n")
        val body = classBody(fixture)

        val result = fixture.apply(
            BlockEdit.Move(
                BlockRef(fieldNamed(fixture, "int b").id),
                SlotRef(BlockRef(body.id), 0, 0),
            ),
        )

        assertEquals("class C {\n    $marker\n    int b;\nint a;\n}\n", result)
    }

    private companion object {
        val marker: String = "/" + "/ about b"
    }
}
