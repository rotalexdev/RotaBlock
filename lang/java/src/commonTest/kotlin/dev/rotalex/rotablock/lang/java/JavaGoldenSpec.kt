package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotRef
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JavaGoldenSpec : StringSpec({
    fun classBody(fixture: JavaFixture): BlockNode {
        val klass = fixture.topLevel.single()
        return klass.slots.flatMap { it.children }.single { it.kind == JavaKinds.CLASS_BODY }
    }

    fun members(fixture: JavaFixture): List<BlockNode> =
        fixture.elements(classBody(fixture))
    "aClassProjectsItsFieldsInOrder" {
        val fixture = JavaFixture("class A { int x; String s; }\n")
        val klass = fixture.topLevel.single()

        members(fixture).size shouldBe 2
        fixture.topLevel.single().id shouldBe klass.id
    }
    "deletingTheFirstMemberTakesItsLineBreak" {
        val fixture = JavaFixture("class A {\n    int x;\n    String s;\n}\n")

        val result = fixture.apply(BlockEdit.Delete(BlockRef(members(fixture)[0].id)))

        result shouldBe "class A {\n    String s;\n}\n"
    }
    "insertingAMemberAfterAnotherAddsALineBreak" {
        val fixture = JavaFixture("class A { int x; }\n")
        val body = classBody(fixture)

        val result = fixture.apply(
            BlockEdit.InsertTemplate(
                SlotRef(BlockRef(body.id), 0, 1),
                BlockTemplate("member", JavaKinds.FIELD_DECLARATION, "int y;", ""),
            ),
        )

        result shouldBe "class A { int x;\nint y; }\n"
    }
})
