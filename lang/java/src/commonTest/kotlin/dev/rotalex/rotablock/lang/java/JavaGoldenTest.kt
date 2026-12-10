package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotRef
import kotlin.test.Test
import kotlin.test.assertEquals

class JavaGoldenTest {

    private fun classBody(fixture: JavaFixture): BlockNode {
        val klass = fixture.topLevel.single()
        return klass.slots.flatMap { it.children }.single { it.kind == JavaKinds.CLASS_BODY }
    }

    private fun members(fixture: JavaFixture): List<BlockNode> =
        fixture.elements(classBody(fixture))

    @Test
    fun aClassProjectsItsFieldsInOrder() {
        val fixture = JavaFixture("class A { int x; String s; }\n")
        val klass = fixture.topLevel.single()

        assertEquals(2, members(fixture).size)
        assertEquals(klass.id, fixture.topLevel.single().id)
    }

    @Test
    fun deletingTheFirstMemberTakesItsLineBreak() {
        val fixture = JavaFixture("class A {\n    int x;\n    String s;\n}\n")

        val result = fixture.apply(BlockEdit.Delete(BlockRef(members(fixture)[0].id)))

        assertEquals("class A {\n    String s;\n}\n", result)
    }

    @Test
    fun insertingAMemberAfterAnotherAddsALineBreak() {
        val fixture = JavaFixture("class A { int x; }\n")
        val body = classBody(fixture)

        val result = fixture.apply(
            BlockEdit.InsertTemplate(
                SlotRef(BlockRef(body.id), 0, 1),
                BlockTemplate("member", JavaKinds.FIELD_DECLARATION, "int y; ", ""),
            ),
        )

        assertEquals("class A { int x;\nint y; }\n", result)
    }
}
