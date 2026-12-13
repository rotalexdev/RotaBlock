package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.SlotRef
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JavaCommentOwnershipSpec : StringSpec({
    fun classBody(fixture: JavaFixture): BlockNode {
        val klass = fixture.topLevel.single()
        return klass.slots.flatMap { it.children }.single { it.kind == JavaKinds.CLASS_BODY }
    }

    fun fieldNamed(fixture: JavaFixture, name: String): BlockNode =
        fixture.elements(classBody(fixture)).single { block ->
            fixture.text.substring(block.range.start, block.range.end).contains(name)
        }
    "deletingAFieldRemovesItsLeadingComment" {
        val fixture = JavaFixture("class C {\n    int a;\n    $marker\n    int b;\n}\n")

        val result = fixture.apply(BlockEdit.Delete(BlockRef(fieldNamed(fixture, "int b").id)))

        result shouldBe "class C {\n    int a;\n}\n"
    }
    "movingAFieldMovesItsLeadingComment" {
        val fixture = JavaFixture("class C {\n    int a;\n    $marker\n    int b;\n}\n")
        val body = classBody(fixture)

        val result = fixture.apply(
            BlockEdit.Move(
                BlockRef(fieldNamed(fixture, "int b").id),
                SlotRef(BlockRef(body.id), 0, 0),
            ),
        )

        result shouldBe "class C {\n    $marker\n    int b;\nint a;\n}\n"
    }
}) {
    private companion object {
        val marker: String = "/" + "/ about b"
    }
}
